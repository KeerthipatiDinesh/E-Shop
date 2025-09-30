package com.orderservice.client;

import com.orderservice.dto.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@FeignClient(name = "payment-service", url = "${payment.service.url:http://localhost:8086}")
public interface PaymentClient {

    @PostMapping("/payments/charge")
    Response<Map<String,Object>> charge(@RequestBody Map<String,Object> payload,
                                        @RequestHeader(value = "X-Simulate-Fail", required = false) String simulateFail);
}
