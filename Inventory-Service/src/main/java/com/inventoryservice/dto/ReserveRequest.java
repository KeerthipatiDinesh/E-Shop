package com.inventoryservice.dto;


import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReserveRequest {
    private Long productId;
    private Integer quantity;
}

