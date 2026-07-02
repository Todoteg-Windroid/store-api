package com.todoteg.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class CollectionFilters {

    @JsonSetter(nulls = Nulls.AS_EMPTY)
    private List<String> tagNames = new ArrayList<>();

    private BigDecimal minPrice;

    private BigDecimal maxPrice;

    // "product" | "service" | null (means all)
    private String type;

    // "price-low" | "price-high" | "latest"
    private String sort = "latest";
}
