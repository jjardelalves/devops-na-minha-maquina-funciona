package com.ccufcg.devops261.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemCarrinhoDTO {
    private Long id;
    private Long userId;
    private Long productId;
    private String productName;
    private Double productPrice;
    private Integer quantity;
}