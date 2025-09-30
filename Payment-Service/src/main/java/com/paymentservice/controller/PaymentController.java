package com.paymentservice.controller;


import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.paymentservice.dto.PaymentRequest;
import com.paymentservice.dto.Response;
import com.paymentservice.dto.ResponseStatus;
import com.paymentservice.service.PaymentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/payments")
@Slf4j
@RequiredArgsConstructor
public class PaymentController {

	
	private final PaymentService paymentService;

    @Value("${app.internal-secret}")
    private String internalSecret;

    @PostMapping("/charge")
    public Response<Map<String,Object>> charge(@RequestBody PaymentRequest req,
                                               @RequestHeader("X-Internal-Secret") String secret,
                                               @RequestHeader(value = "X-Simulate-Fail", required = false) String simulateFailHeader,
                                               @RequestParam(value = "fail", required = false) Boolean failParam) {

        if (!internalSecret.equals(secret)) {
            log.warn("Unauthorized request to payment.charge orderId={}", req.getOrderId());
            return new Response<>(ResponseStatus.UNAUTHORIZED, "Unauthorized");
        }

        boolean simulateFail = false;
        if (simulateFailHeader != null) {
            simulateFail = simulateFailHeader.trim().toLowerCase().contains("payment");
        } else if (Boolean.TRUE.equals(failParam)) {
            simulateFail = true;
        }

        log.debug("payment.charge API hit orderId={} method={} simulateFail={}",
                req.getOrderId(), req.getMethod(), simulateFail);

        return paymentService.charge(req, simulateFail);
    }
	
//    @PostMapping("/charge")
//    public Response<Map<String,Object>> charge(@RequestBody Map<String,Object> payload,
//                                               @RequestHeader(value = "X-Simulate-Fail", required = false) String simulateFailHeader,
//                                               @RequestParam(value = "fail", required = false) Boolean failParam) {
//
//        log.debug("payment.charge called payload={} X-Simulate-Fail={} failParam={}", payload, simulateFailHeader, failParam);
//
//        boolean shouldFail = false;
//        if (simulateFailHeader != null) {
//            String v = simulateFailHeader.trim().toLowerCase();
//            shouldFail = v.contains("payment"); // header "payment" means fail payment
//        } else if (Boolean.TRUE.equals(failParam)) {
//            shouldFail = true;
//        }
//
//        Map<String,Object> body = new HashMap<>();
//        if (!shouldFail) {
//            String paymentId = UUID.randomUUID().toString();
//            body.put("success", true);
//            body.put("paymentId", paymentId);
//            body.put("message", "Charged (payment-service)");
//            log.info("payment.charge success orderId={} paymentId={}", payload.get("orderId"), paymentId);
//            return new Response<>(ResponseStatus.SUCCESS, "Charged", body);
//        } else {
//            body.put("success", false);
//            body.put("message", "Payment failed (simulated by header)");
//            log.warn("payment.charge simulated failure for orderId={}", payload.get("orderId"));
//            return new Response<>(ResponseStatus.BAD_REQUEST, "Payment failed", body);
//        }
//    }
}

