package com.orderservice.controller;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.orderservice.dto.CheckoutRequest;
import com.orderservice.dto.Response;
import com.orderservice.entity.Order;
import com.orderservice.service.OrderService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final OrderService orderService;

    private Long headerToUserId(String header) { try { return Long.parseLong(header); } catch (Exception ex) { return null; } }


    @PostMapping("/checkout")
    public ResponseEntity<Response<Map<String,Object>>> checkout(
            @RequestHeader("X-User-Id") String userIdHeader,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestHeader(value = "X-Simulate-Fail", required = false) String simulateFail, // NEW
            @RequestBody CheckoutRequest req) {

        Long userId = headerToUserId(userIdHeader);
        log.debug("API /orders/checkout hit userId={} idempotencyKey={} simulateFail={}", userId, idempotencyKey, simulateFail);

        Response<Map<String,Object>> resp = orderService.checkout(userId, req, idempotencyKey, simulateFail); // pass header
        log.debug("API /orders/checkout resp code={} message={}", resp.getCode(), resp.getMessage());
        return ResponseEntity.status(resp.getCode()).body(resp);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Response<Map<String,Object>>> getOrder(
            @RequestHeader("X-User-Id") String userIdHeader,
            @PathVariable("id") Long id) {
        Long userId = headerToUserId(userIdHeader);
        Response<Map<String,Object>> resp = orderService.getOrder(userId, id);
        return ResponseEntity.status(resp.getCode()).body(resp);
    }

    @GetMapping("/me")
    public ResponseEntity<Response<List<Order>>> myOrders(@RequestHeader("X-User-Id") String userIdHeader) {
        Long userId = headerToUserId(userIdHeader);
        Response<List<Order>> resp = orderService.getOrdersForUser(userId);
        return ResponseEntity.status(resp.getCode()).body(resp);
    }


    @PostMapping("/{id}/cancel")
    public ResponseEntity<Response<Void>> cancelOrder(
            @RequestHeader("X-User-Id") String userIdHeader,
            @PathVariable("id") Long id) {
        Long userId = headerToUserId(userIdHeader);
        Response<Void> resp = orderService.cancelOrder(userId, id);
        return ResponseEntity.status(resp.getCode()).body(resp);
    }
}

