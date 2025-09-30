package com.orderservice.dto;

import lombok.*;
import java.math.BigDecimal;

@Data @NoArgsConstructor @AllArgsConstructor
public class CartItemDto {
    private Long productId;
    private String name;
    private Integer qty;
    private BigDecimal price;
}

