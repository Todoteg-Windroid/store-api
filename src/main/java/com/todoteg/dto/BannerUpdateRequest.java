package com.todoteg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BannerUpdateRequest {
    private String imageUrl;
    private String title;
    private String subtitle;
    private String linkUrl;
    private Integer position;
    private Boolean active;
    private Long productId;
}
