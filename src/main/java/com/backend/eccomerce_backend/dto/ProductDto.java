package com.backend.eccomerce_backend.dto;

import lombok.Data;

@Data
public class ProductDto {
    private Long id;
    private String name;
    private String insertDate;
    private String description;
    private String categoryName;
    private String image;
    private Double price;
}
