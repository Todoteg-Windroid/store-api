package com.todoteg.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * El cliente solo indica QUÉ compra y A DÓNDE se envía.
 * La cuenta sale del JWT, el monto se calcula desde la BD
 * y el estado lo decide el servidor (nunca el navegador).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreateRequest {
    @NotNull
    @NotEmpty
    private List<DetailProductRequest> shopping;

    /**
     * Dirección de envío elegida por el usuario. Si es null,
     * se usa la dirección predeterminada de la cuenta.
     */
    private Long addressId;

    /**
     * Forma de entrega elegida (SHIPPING/PICKUP/TO_ARRANGE). Puede ser null
     * si el carrito es 100% digital; el servidor valida la coherencia.
     */
    private String deliveryMethod;
}
