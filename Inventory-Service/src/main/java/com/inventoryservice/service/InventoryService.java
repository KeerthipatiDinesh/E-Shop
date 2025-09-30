package com.inventoryservice.service;



import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.inventoryservice.dto.ReserveRequest;
import com.inventoryservice.dto.Response;
import com.inventoryservice.dto.ResponseStatus;
import com.inventoryservice.entity.Inventory;
import com.inventoryservice.repository.InventoryRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final RedisTemplate<String, String> redis;

    public Response<Map<String, Object>> checkStock(Long productId) {
        log.debug("checkStock called: productId={}", productId);
        Optional<Inventory> opt = inventoryRepository.findByProductId(productId);

        if (opt.isEmpty()) {
            log.warn("checkStock - product not found in inventory: {}", productId);
            return new Response<>(ResponseStatus.NOT_FOUND, "Product not found", null);
        }

        Inventory inv = opt.get();
        log.info("checkStock - productId={} quantity={}", inv.getProductId(), inv.getQuantity());

        Map<String, Object> data = new HashMap<>();
        data.put("productId", inv.getProductId());
        data.put("quantity", inv.getQuantity());

        return new Response<>(ResponseStatus.SUCCESS, "Stock fetched successfully", data);
    }

    public Response<Map<String, Object>> reserveStock(ReserveRequest req) {
        log.debug("reserveStock called: productId={}, qty={}", req.getProductId(), req.getQuantity());
        Inventory inv = inventoryRepository.findByProductId(req.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (inv.getQuantity() < req.getQuantity()) {
            log.warn("reserveStock - insufficient stock for productId={} (available={}, requested={})",
                    inv.getProductId(), inv.getQuantity(), req.getQuantity());
            return new Response<>(ResponseStatus.NOT_FOUND, "Insufficient stock", null);
        }

        inv.setQuantity(inv.getQuantity() - req.getQuantity());
        inventoryRepository.save(inv);
        log.info("reserveStock - reserved {} units for productId={}, remaining={}", req.getQuantity(),
                inv.getProductId(), inv.getQuantity());

        // store reservation in Redis for rollback in case of payment failure
        String key = "RESERVE:" + req.getProductId();
        redis.opsForValue().set(key, req.getQuantity().toString());

        Map<String, Object> data = new HashMap<>();
        data.put("reserved", req.getQuantity());
        data.put("remaining", inv.getQuantity());

        return new Response<>(ResponseStatus.SUCCESS, "Stock reserved", data);
    }

    public Response<Map<String, Object>> releaseStock(ReserveRequest req) {
        log.debug("releaseStock called: productId={}, qty={}", req.getProductId(), req.getQuantity());
        Inventory inv = inventoryRepository.findByProductId(req.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        inv.setQuantity(inv.getQuantity() + req.getQuantity());
        inventoryRepository.save(inv);
        log.info("releaseStock - released {} units for productId={}, new quantity={}", req.getQuantity(),
                inv.getProductId(), inv.getQuantity());

        redis.delete("RESERVE:" + req.getProductId());

        Map<String, Object> data = new HashMap<>();
        data.put("released", req.getQuantity());
        data.put("newQuantity", inv.getQuantity());

        return new Response<>(ResponseStatus.SUCCESS, "Stock released", data);
    }

    public Response<Map<String, Object>> updateStock(Long productId, Integer qty) {
        log.debug("updateStock called: productId={}, newQty={}", productId, qty);
        Inventory inv = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        inv.setQuantity(qty);
        inventoryRepository.save(inv);
        log.info("updateStock - updated stock for productId={} newQty={}", inv.getProductId(), inv.getQuantity());

        Map<String, Object> data = new HashMap<>();
        data.put("productId", inv.getProductId());
        data.put("newQuantity", inv.getQuantity());

        return new Response<>(ResponseStatus.SUCCESS, "Stock updated successfully", data);
    }
}

