package com.ccufcg.devops261.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CarrinhoDTO {
    private Long userId;
    private Long productId;
    private String productName;
    private Double productPrice;
    private Integer quantity;
}
