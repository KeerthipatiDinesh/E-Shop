package com.paymentservice.service;


import com.paymentservice.dto.PaymentRequest;
import com.paymentservice.dto.Response;
import com.paymentservice.dto.ResponseStatus;
import com.paymentservice.entity.Payment;
import com.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public Response<Map<String,Object>> charge(PaymentRequest req, boolean simulateFail) {
        log.debug("charge called orderId={} amount={} method={} simulateFail={}",
                req.getOrderId(), req.getAmount(), req.getMethod(), simulateFail);

        boolean success = !simulateFail;

        // Fake validation based on method
        String method = req.getMethod() == null ? "UNKNOWN" : req.getMethod().toUpperCase();
        String message;

        switch (method) {
            case "UPI":
                message = success ? "UPI Payment successful" : "UPI Payment failed";
                break;
            case "CARD":
                message = success ? "Card charged successfully" : "Card declined";
                break;
            case "COD":
                // COD always succeeds, no actual charge
                success = true;
                message = "Cash on Delivery selected, payment pending";
                break;
            default:
                success = false;
                message = "Unsupported payment method";
        }

        Payment payment = Payment.builder()
                .orderId(req.getOrderId())
                .amount(req.getAmount())
                .method(method)
                .status(success ? "SUCCESS" : "FAILED")
                .transactionId(UUID.randomUUID().toString())
                .createdAt(LocalDateTime.now())
                .build();

        paymentRepository.save(payment);
        log.info("charge - saved payment id={} orderId={} method={} status={}",
                payment.getId(), payment.getOrderId(), payment.getMethod(), payment.getStatus());

        Map<String,Object> data = new HashMap<>();
        data.put("success", success);
        data.put("paymentId", payment.getId());
        data.put("transactionId", payment.getTransactionId());
        data.put("status", payment.getStatus());
        data.put("method", payment.getMethod());

        return new Response<>(
                success ? ResponseStatus.SUCCESS : ResponseStatus.BAD_REQUEST,
                message,
                data
        );
    }
}

