package com.orderservice.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.orderservice.client.InventoryClient;
import com.orderservice.client.PaymentClient;
import com.orderservice.dto.CartItemDto;
import com.orderservice.dto.CheckoutRequest;
import com.orderservice.dto.Response;
import com.orderservice.dto.ResponseStatus;
import com.orderservice.entity.Order;
import com.orderservice.entity.OrderItem;
import com.orderservice.outbox.Outbox;
import com.orderservice.outbox.OutboxRepository;
import com.orderservice.repository.OrderItemRepository;
import com.orderservice.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;
    private final RedisTemplate<String, String> redis; // your RedisTemplate<String,String> bean
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String IDEMPOTENCY_PREFIX = "IDEMPOTENCY:";

    /**
     * Checkout orchestration:
     *  - idempotency checked/marked by IdempotencyFilter (IN_PROGRESS reserved)
     *  - create order PENDING
     *  - call inventory.reserve(...) with X-Simulate-Fail header forwarded
     *  - call payment.charge(...) with X-Simulate-Fail header forwarded
     *  - on success set CONFIRMED and write final idempotency value (orderId)
     *  - on failures set appropriate order state and also write final idempotency value
     */
    @Transactional
    public Response<Map<String,Object>> checkout(Long userId, CheckoutRequest req, String idempotencyKey, String simulateFail) {
        log.debug("checkout called userId={} itemsCount={} idempotencyKey={} simulateFail={}",
                userId, req == null ? 0 : (req.getItems() == null ? 0 : req.getItems().size()), idempotencyKey, simulateFail);

        if (req == null || req.getItems() == null || req.getItems().isEmpty()) {
            log.warn("checkout - empty cart userId={}", userId);
            return new Response<>(ResponseStatus.BAD_REQUEST, "Cart is empty");
        }

        String redisKey = IDEMPOTENCY_PREFIX + idempotencyKey;
        String existing = redis.opsForValue().get(redisKey);
        if (existing != null && !"IN_PROGRESS".equals(existing)) {
            log.info("checkout - duplicate idempotencyKey {} -> existingOrderId={}", idempotencyKey, existing);
            Map<String,Object> body = new HashMap<>();
            body.put("orderId", Long.parseLong(existing));
            body.put("status", "DUPLICATE");
            return new Response<>(ResponseStatus.CONFLICT, "Duplicate request", body);
        }

        // create order (PENDING)
        BigDecimal total = req.getItems().stream()
                .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQty())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order();
        order.setUserId(userId);
        order.setStatus("PENDING");
        order.setTotalAmount(total);
        order = orderRepository.save(order);
        log.debug("checkout - created order id={} total={}", order.getId(), total);

        // reserve inventory
        Response<Map<String,Object>> invResp;
        try {
            Map<String,Object> invPayload = new HashMap<>();
            invPayload.put("orderId", order.getId());
            invPayload.put("items", req.getItems());
            invResp = inventoryClient.reserve(invPayload);
        } catch (Exception ex) {
            log.error("checkout - inventory.reserve exception orderId={} err={}", order.getId(), ex.toString());
            order.setStatus("ON_HOLD");
            orderRepository.save(order);
            redis.opsForValue().set(redisKey, String.valueOf(order.getId()));
            return new Response<>(ResponseStatus.SERVER_ERROR, "Inventory service unavailable");
        }

        Map<String,Object> invData = invResp.getData();
        boolean invSuccess = invData != null && Boolean.TRUE.equals(invData.get("success"));
        if (!invSuccess) {
            log.warn("checkout - inventory reserve failed orderId={} resp={}", order.getId(), invData);
            order.setStatus("ON_HOLD");
            orderRepository.save(order);
            redis.opsForValue().set(redisKey, String.valueOf(order.getId()));
            Map<String,Object> body = new HashMap<>();
            body.put("orderId", order.getId());
            body.put("inventoryMessage", invData == null ? invResp.getMessage() : invData.get("message"));
            return new Response<>(ResponseStatus.TOO_MANY_REQUESTS, "Inventory reserve failed", body);
        }

        // --- Payment Handling ---
        String method = req.getPaymentMethod() == null ? "UNKNOWN" : req.getPaymentMethod().toUpperCase();
        Response<Map<String,Object>> payResp = null;
        Map<String,Object> payData = null;
        boolean paySuccess = false;

        if ("COD".equals(method)) {
            // Cash on Delivery → mark confirmed, no payment service call
            log.info("checkout - COD selected, skipping payment service orderId={}", order.getId());
            paySuccess = true;
            payData = new HashMap<>();
            payData.put("success", true);
            payData.put("paymentId", null);
            payData.put("status", "PENDING_CASH");
            payData.put("method", "COD");
        } else if ("UPI".equals(method) || "CARD".equals(method)) {
            try {
                Map<String,Object> payPayload = new HashMap<>();
                payPayload.put("orderId", order.getId());
                payPayload.put("amount", order.getTotalAmount());
                payPayload.put("method", method);
                payResp = paymentClient.charge(payPayload, simulateFail);
            } catch (Exception ex) {
                log.error("checkout - payment.charge exception orderId={} err={}", order.getId(), ex.toString());
                // attempt release
                try {
                    Map<String,Object> rel = new HashMap<>();
                    rel.put("orderId", order.getId());
                    inventoryClient.release(rel);
                } catch (Exception ex2) {
                    log.warn("checkout - inventory.release failed after payment exception orderId={} err={}", order.getId(), ex2.toString());
                }
                order.setStatus("PAYMENT_ERROR");
                orderRepository.save(order);
                redis.opsForValue().set(redisKey, String.valueOf(order.getId()));
                return new Response<>(ResponseStatus.SERVER_ERROR, "Payment service unavailable");
            }

            payData = payResp.getData();
            paySuccess = payData != null && Boolean.TRUE.equals(payData.get("success"));
            if (!paySuccess) {
                log.warn("checkout - payment failed orderId={} payResp={}", order.getId(), payResp);
                try {
                    Map<String,Object> rel = new HashMap<>();
                    rel.put("orderId", order.getId());
                    inventoryClient.release(rel);
                } catch (Exception ex) {
                    log.warn("checkout - inventory.release failed after payment failure orderId={} err={}", order.getId(), ex.toString());
                }
                order.setStatus("PAYMENT_FAILED");
                orderRepository.save(order);
                redis.opsForValue().set(redisKey, String.valueOf(order.getId()));
                Map<String,Object> body = new HashMap<>();
                body.put("orderId", order.getId());
                body.put("paymentMessage", payData == null ? payResp.getMessage() : payData.get("message"));
                return new Response<>(ResponseStatus.BAD_REQUEST, "Payment failed", body);
            }
        } else {
            log.warn("checkout - unsupported payment method orderId={} method={}", order.getId(), method);
            order.setStatus("PAYMENT_FAILED");
            orderRepository.save(order);
            redis.opsForValue().set(redisKey, String.valueOf(order.getId()));
            return new Response<>(ResponseStatus.BAD_REQUEST, "Unsupported payment method");
        }

        // SUCCESS → mark CONFIRMED
        order.setStatus("CONFIRMED");
        Object pid = payData.get("paymentId");
        order.setPaymentId(pid == null ? null : pid.toString());
        orderRepository.save(order); // within same tx

        for (CartItemDto item : req.getItems()) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProductId(item.getProductId());
            orderItem.setName(item.getName());
            orderItem.setQty(item.getQty());
            orderItem.setPrice(item.getPrice());
            orderItem.setSubtotal(item.getPrice().multiply(BigDecimal.valueOf(item.getQty())));
            orderItemRepository.save(orderItem);
        }

        // Outbox event
        Map<String,Object> event = new HashMap<>();
        event.put("eventType", "orders.created");
        event.put("orderId", order.getId());
        event.put("userId", order.getUserId());
        event.put("status", order.getStatus());
        event.put("total", order.getTotalAmount());
        event.put("createdAt", order.getCreatedAt() == null ? null : order.getCreatedAt().toString());

        String jsonPayload;
        try {
            jsonPayload = objectMapper.writeValueAsString(event);
        } catch (Exception ex) {
            log.error("checkout - failed to serialize event for orderId={} err={}", order.getId(), ex.toString());
            jsonPayload = "{\"orderId\":" + order.getId() + ",\"status\":\"" + order.getStatus() + "\"}";
        }

        Outbox outbox = Outbox.builder()
                .topic("orders.created")
                .payload(jsonPayload)
                .published(false)
                .build();
        outboxRepository.save(outbox);
        log.info("checkout - saved outbox id={} orderId={}", outbox.getId(), order.getId());

        redis.opsForValue().set(redisKey, String.valueOf(order.getId()));

        Map<String,Object> out = new HashMap<>();
        out.put("orderId", order.getId());
        out.put("status", order.getStatus());
        out.put("paymentId", order.getPaymentId());
        out.put("paymentMethod", method);

        log.info("checkout - order confirmed and outbox queued orderId={} outboxId={}", order.getId(), outbox.getId());
        return new Response<>(ResponseStatus.CREATED, "Order placed successfully", out);
    }


    // --- helper read endpoints (keep concise) ---

    public Response<Map<String,Object>> getOrder(Long userId, Long orderId) {
        log.debug("getOrder called userId={} orderId={}", userId, orderId);
        Optional<Order> o = orderRepository.findById(orderId);
        if (o.isEmpty() || !Objects.equals(o.get().getUserId(), userId)) {
            log.warn("getOrder - not found or forbidden userId={} orderId={}", userId, orderId);
            return new Response<>(ResponseStatus.NOT_FOUND, "Order not found");
        }
        Map<String,Object> body = new HashMap<>();
        body.put("order", o.get());
        return new Response<>(ResponseStatus.SUCCESS, "Order fetched", body);
    }

    public Response<List<Order>> getOrdersForUser(Long userId) {
        log.debug("getOrdersForUser userId={}", userId);
        List<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return new Response<>(ResponseStatus.SUCCESS, "Orders fetched", orders);
    }

    @Transactional
    public Response<Void> cancelOrder(Long userId, Long orderId) {
        log.debug("cancelOrder userId={} orderId={}", userId, orderId);
        Optional<Order> o = orderRepository.findById(orderId);
        if (o.isEmpty() || !Objects.equals(o.get().getUserId(), userId)) {
            log.warn("cancelOrder - not found or forbidden userId={} orderId={}", userId, orderId);
            return new Response<>(ResponseStatus.NOT_FOUND, "Order not found or forbidden");
        }
        Order order = o.get();
        if (!"CONFIRMED".equals(order.getStatus()) && !"PENDING".equals(order.getStatus())) {
            log.warn("cancelOrder - invalid state orderId={} state={}", orderId, order.getStatus());
            return new Response<>(ResponseStatus.BAD_REQUEST, "Order cannot be cancelled in current state");
        }
        order.setStatus("CANCELLED");
        orderRepository.save(order);

        // release inventory best-effort
        try {
            Map<String,Object> rel = new HashMap<>();
            rel.put("orderId", order.getId());
            inventoryClient.release(rel);
            log.debug("cancelOrder - inventory.release called for orderId={}", order.getId());
        } catch (Exception ex) {
            log.warn("cancelOrder - inventory.release failed orderId={} err={}", order.getId(), ex.toString());
        }

        log.info("cancelOrder - cancelled orderId={} by userId={}", orderId, userId);
        return new Response<>(ResponseStatus.SUCCESS, "Order cancelled");
    }
}