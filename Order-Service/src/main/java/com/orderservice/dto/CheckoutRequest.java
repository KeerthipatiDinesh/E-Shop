package com.orderservice.dto;

import lombok.*;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class CheckoutRequest {
    private List<CartItemDto> items;
    private String paymentMethod;
    private Long shippingAddressId;
}

