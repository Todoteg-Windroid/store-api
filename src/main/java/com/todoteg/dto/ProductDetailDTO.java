package com.todoteg.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailDTO {
    private Long id;
    private List<String> images;
    private String title;
    private String description;
    private List<String> sizes;
    private List<String> tags;
    private List<String> colors;
    private String price;
    private Integer stock;
}