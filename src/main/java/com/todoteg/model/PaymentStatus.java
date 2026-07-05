package com.todoteg.model;

public enum PaymentStatus {
    /** Orden de pago creada en la pasarela, esperando aprobación del cliente. */
    CREATED,
    /** Pago capturado y verificado por la pasarela. */
    COMPLETED,
    /** La pasarela rechazó o falló la captura. */
    FAILED,
    /** Checkout abandonado o reemplazado por uno nuevo. */
    CANCELLED
}
