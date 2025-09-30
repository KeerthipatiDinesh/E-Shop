package com.userservice.client;


import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/*
  NOTE:
  - Call AuthService directly (not through Gateway) so the internal secret header stays intact.
  - If AuthService runs on 8081 and exposes /auth/internal/users/{id}, we set this url.
*/
@FeignClient(
    name = "auth-service",
    url = "http://localhost:8081/auth/internal/users",
    configuration = com.userservice.config.FeignConfig.class
)
public interface AuthClient {
    @GetMapping("/{id}")
    Map<String, Object> getUserByIdRaw(@PathVariable("id") Long id);
}

