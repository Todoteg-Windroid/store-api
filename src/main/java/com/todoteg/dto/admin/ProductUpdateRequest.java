package com.todoteg.dto.admin;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductUpdateRequest {
    private String title;
    private BigDecimal price;
    private String description;
    private String slug;
    private Integer stock;
    private String status;
    private List<Long> sizeIds;
    private List<Long> colorIds;
    private List<Long> tagIds;
}