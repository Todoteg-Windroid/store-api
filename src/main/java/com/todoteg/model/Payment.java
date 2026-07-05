package com.todoteg.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Registro de un intento de pago contra una pasarela externa.
 * La orden local es la fuente de verdad del monto; este registro
 * guarda lo que la pasarela reportó para poder auditar/conciliar.
 */
@Entity
@Table(name = "store_payment")
@Getter
@Setter
@ToString(exclude = "order")
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /** Pasarela usada: PAYPAL, WOMPI, etc. */
    @Column(nullable = false, length = 20)
    private String provider;

    /** ID de la orden en la pasarela (ej. PayPal Order ID). */
    @Column(name = "provider_order_id", unique = true, length = 64)
    private String providerOrderId;

    /** ID de la captura/transacción confirmada en la pasarela. */
    @Column(name = "provider_capture_id", length = 64)
    private String providerCaptureId;

    /** Monto en la moneda base de la tienda (COP o USD según store.currency). */
    @Column(name = "amount_base", nullable = false, precision = 12, scale = 2)
    private BigDecimal amountBase;

    @Column(name = "base_currency", length = 3)
    private String baseCurrency;

    /** Monto efectivamente cobrado por la pasarela (USD para PayPal). */
    @Column(name = "amount_charged", precision = 12, scale = 2)
    private BigDecimal amountCharged;

    @Column(name = "charged_currency", length = 3)
    private String chargedCurrency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.CREATED;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
