package com.todoteg.dto.admin;

import java.util.List;

import com.todoteg.dto.ImageDTO;
import com.todoteg.dto.TagDTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductAdminResponse {
    private Long id;
    private String title;
    private String price;
    private String description;
    private String slug;
    private Integer stock;
    private String status;
    private String published;
    private List<SizeDTO> sizes;
    private List<ColorDTO> colors;
    private List<TagDTO> tags;
    private List<ImageDTO> images;
}