package com.todoteg.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductListDTO {
    private Long id;
    private String image;
    private String title;
    private String slug;
    private List<String> sizes;
    private List<String> colors;
    private String price;
    private Integer stock;
}