package com.todoteg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PayPalOrderResponse {
    /** ID de la orden en PayPal, que el SDK de JS usa para abrir el popup. */
    private String paypalOrderId;
}
