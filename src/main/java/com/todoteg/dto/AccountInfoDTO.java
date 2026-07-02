package com.todoteg.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AccountInfoDTO {
    private Long id;
    private Object favorite; // puede ser lista o string

    @JsonProperty("pointsPerPurchase")
    private Integer pointsPerPurchase;

    /** Dirección predeterminada formateada (compatibilidad con clientes existentes) */
    private String address;

    /** Todas las direcciones de la cuenta, la predeterminada primero */
    private List<AddressDTO> addresses;

    @JsonProperty("isActive")
    private Boolean isActive;
}