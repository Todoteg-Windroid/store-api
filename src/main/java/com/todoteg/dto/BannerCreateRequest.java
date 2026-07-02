package com.todoteg.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BannerCreateRequest {

    @NotBlank
    private String imageUrl;

    @NotBlank
    private String title;

    private String subtitle;

    private String linkUrl;

    private Integer position = 0;

    private Boolean active = true;

    private Long productId;
}
