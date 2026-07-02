package com.todoteg.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload para crear/actualizar una dirección en formato internacional.
 * country, addressLine1 y city son obligatorios; el resto depende del país.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddressRequest {

    @NotBlank
    private String country;

    @NotBlank
    private String addressLine1;

    private String addressLine2;

    @NotBlank
    private String city;

    private String state;

    private String postalCode;

    private String district;

    private Boolean isDefault;
}
