package com.ccufcg.devops261.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProdutoDTO {
    private String name;
    private String description;
    private Double price;
    private Integer stock;
}
