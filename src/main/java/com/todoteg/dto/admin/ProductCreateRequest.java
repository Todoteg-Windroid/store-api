package com.todoteg.dto.admin;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductCreateRequest {
    @NotBlank
    private String title;
    
    @NotNull
    private BigDecimal price;
    
    @NotBlank
    private String description;
    
    @NotBlank
    private String slug;
    
    @NotNull
    private Integer stock;
    
    private String status; // "draft" o "published"
    
    private List<Long> sizeIds;    // IDs de tallas
    private List<Long> colorIds;   // IDs de colores
    private List<Long> tagIds;     // IDs de tags
}