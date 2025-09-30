package com.inventoryservice.controller;


import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inventoryservice.dto.ReserveRequest;
import com.inventoryservice.dto.Response;
import com.inventoryservice.dto.ResponseStatus;
import com.inventoryservice.service.InventoryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/inventory")
@Slf4j
@RequiredArgsConstructor
public class InventoryController {

	@Value("${app.internal-secret}")
    private String internalSecret;

	private final InventoryService inventoryService;

    @GetMapping("/{productId}")
    public Response<Map<String,Object>> checkStock(@PathVariable Long productId) {
        log.debug("API: GET /inventory/{} -> checkStock", productId);
        return inventoryService.checkStock(productId);
    }

    @PostMapping("/reserve")
    public Response<Map<String,Object>> reserve(@RequestBody ReserveRequest req,
                                                @RequestHeader("X-Internal-Secret") String secret) {
        if (!internalSecret.equals(secret)) {
            log.warn("Unauthorized request to inventory.reserve with invalid secret");
            return new Response<>(ResponseStatus.UNAUTHORIZED, "Unauthorized");
        }
        return inventoryService.reserveStock(req);
    }

    @PostMapping("/release")
    public Response<Map<String,Object>> release(@RequestBody ReserveRequest req,
                                                @RequestHeader("X-Internal-Secret") String secret) {
        if (!internalSecret.equals(secret)) {
            log.warn("Unauthorized request to inventory.release with invalid secret");
            return new Response<>(ResponseStatus.UNAUTHORIZED, "Unauthorized");
        }
        return inventoryService.releaseStock(req);
    }

    @PutMapping("/{productId}")
    public Response<Map<String,Object>> updateStock(@PathVariable Long productId,
                                                    @RequestParam Integer qty) {
        log.debug("API: PUT /inventory/{}?qty={} -> updateStock", productId, qty);
        return inventoryService.updateStock(productId, qty);
    }
	
}	
//    @PostMapping("/reserve")
//    public Response<Map<String,Object>> reserve(@RequestBody Map<String,Object> payload,
//                                                @RequestHeader(value = "X-Simulate-Fail", required = false) String simulateFailHeader,
//                                                @RequestParam(value = "fail", required = false) Boolean failParam) {
//
//        log.debug("inventory.reserve called payload={} X-Simulate-Fail={} failParam={}", payload, simulateFailHeader, failParam);
//
//        // header takes precedence
//        boolean shouldFail = false;
//        if (simulateFailHeader != null) {
//            // Accept values like: inventory  OR payment OR inventory,payment
//            String v = simulateFailHeader.trim().toLowerCase();
//            shouldFail = v.contains("inventory");
//        } else if (Boolean.TRUE.equals(failParam)) {
//            shouldFail = true;
//        }
//
//        boolean success = !shouldFail;
//        Map<String,Object> body = new HashMap<>();
//        body.put("success", success);
//        body.put("message", success ? "Reserved (inventory-service)" : "Reserve failed (simulated by header)");
//
//        log.debug("inventory.reserve response orderId={} success={}", payload.get("orderId"), success);
//        return new Response<>(success ? ResponseStatus.SUCCESS : ResponseStatus.BAD_REQUEST,
//                success ? "Reserved" : "Reserve failed", body);
//    }
//
//    @PostMapping("/release")
//    public Response<Map<String,Object>> release(@RequestBody Map<String,Object> payload,
//                                                @RequestHeader(value = "X-Simulate-Fail", required = false) String simulateFailHeader) {
//
//        log.debug("inventory.release called payload={} X-Simulate-Fail={}", payload, simulateFailHeader);
//
//        // Release should usually succeed even if simulate says fail; return success for demo
//        Map<String,Object> body = new HashMap<>();
//        body.put("success", true);
//        body.put("message", "Released (inventory-service)");
//        return new Response<>(ResponseStatus.SUCCESS, "Released", body);
//    }
//}

