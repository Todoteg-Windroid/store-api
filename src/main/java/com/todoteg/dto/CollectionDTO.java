package com.todoteg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CollectionDTO {

    private Long id;
    private String slug;
    private String title;
    private String description;
    private String heroImageUrl;
    private Boolean active;
    private Integer position;
    private String createdAt;
    private CollectionFilters filters;
}
