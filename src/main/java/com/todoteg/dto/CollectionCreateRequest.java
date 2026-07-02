package com.todoteg.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CollectionCreateRequest {

    @NotBlank
    private String slug;

    @NotBlank
    private String title;

    private String description;

    private String heroImageUrl;

    private Boolean active = true;

    private Integer position = 0;

    private CollectionFilters filters = new CollectionFilters();
}
