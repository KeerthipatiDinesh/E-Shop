package com.orderservice.client;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.orderservice.config.FeignConfig;
import com.orderservice.dto.Response;

@FeignClient(name = "inventory-service", 
url = "${inventory.service.url:http://localhost:8085}", 
configuration = FeignConfig.class)
public interface InventoryClient {

    @PostMapping("/inventory/reserve")
    Response<Map<String,Object>> reserve(@RequestBody Map<String,Object> payload);

    @PostMapping("/inventory/release")
    Response<Map<String,Object>> release(@RequestBody Map<String,Object> payload);
}

