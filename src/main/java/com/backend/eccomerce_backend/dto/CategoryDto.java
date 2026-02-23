package com.backend.eccomerce_backend.dto;

import lombok.Data;

@Data
public class CategoryDto {
    private Long id;
    private String name;
    private String insertDate;
    private String description;
}
