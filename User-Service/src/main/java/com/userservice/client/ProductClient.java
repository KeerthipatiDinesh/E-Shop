package com.userservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.userservice.dto.ProductResponse;
import com.userservice.dto.Response;

@FeignClient(name = "product-service", url = "http://localhost:8083/products")
public interface ProductClient {

    @GetMapping("/{id}")
    Response<ProductResponse> getProductById(@PathVariable("id") Long id);
}

