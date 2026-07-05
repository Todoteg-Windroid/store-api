package com.todoteg.model;

import com.fasterxml.jackson.annotation.JsonCreator;

/**
 * Formas de entrega que puede ofrecer la tienda. A diferencia de un
 * marketplace multi-vendedor, acá el origen es único (la tienda), así
 * que los métodos son consistentes para todo el carrito.
 */
public enum DeliveryMethod {
    /** Envío al domicilio del cliente: requiere dirección. */
    SHIPPING("Envío a domicilio"),
    /** Retiro en el local de la tienda: sin dirección. */
    PICKUP("Retiro en tienda"),
    /** Coordinar la entrega con la tienda por el chat: sin dirección. */
    TO_ARRANGE("Acordar por chat");

    private final String description;

    DeliveryMethod(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /** Solo SHIPPING necesita la dirección del cliente. */
    public boolean requiresAddress() {
        return this == SHIPPING;
    }

    @JsonCreator
    public static DeliveryMethod fromString(String value) {
        if (value == null) return null;
        for (DeliveryMethod method : values()) {
            if (method.name().equalsIgnoreCase(value)) {
                return method;
            }
        }
        throw new IllegalArgumentException("Forma de entrega desconocida: " + value);
    }
}
