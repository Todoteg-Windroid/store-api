package com.todoteg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteProductItemDTO {
    private Long idFa;   // PK de DetailFavoritos — necesario para poder eliminar
    private Long id;     // PK del producto
    private String name;
    private String price;
    private String slug;
    private String image;
}