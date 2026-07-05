package com.todoteg.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.todoteg.dto.OrderCreateRequest;
import com.todoteg.dto.PaymentCaptureResponse;
import com.todoteg.exception.ResourceNotFoundException;
import com.todoteg.model.Account;
import com.todoteg.model.Order;
import com.todoteg.model.OrderStatus;
import com.todoteg.model.Payment;
import com.todoteg.model.PaymentStatus;
import com.todoteg.repository.AccountRepository;
import com.todoteg.repository.CartItemRepository;
import com.todoteg.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Orquesta el ciclo de vida de un pago:
 * crear checkout -> capturar -> verificar -> confirmar orden.
 * El navegador nunca decide montos ni estados; solo dispara estos pasos.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private static final String PROVIDER_PAYPAL = "PAYPAL";

    private final PaymentRepository paymentRepository;
    private final AccountRepository accountRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderService orderService;
    private final PayPalService payPalService;
    private final ExchangeRateService exchangeRateService;
    private final NotificationService notificationService;
    private final ChatNotificationService chatNotificationService;

    /**
     * Margen cambiario (%) que el comercio suma al convertir a USD para
     * cubrirse de la variación diaria de la TRM y del spread de PayPal.
     */
    @Value("${paypal.fx-spread-percent}")
    private BigDecimal fxSpreadPercent;

    /** Moneda base de la tienda (COP o USD). Decide si hay conversión. */
    @Value("${store.currency}")
    private String storeCurrency;

    /**
     * Paso 1 del flujo: crea la orden local (PENDING, con stock reservado y
     * monto calculado desde la BD) y su espejo en PayPal. Si PayPal falla,
     * la transacción revierte la orden local completa.
     */
    @Transactional
    public String createPayPalCheckout(Long userId, OrderCreateRequest request) {
        // Un solo checkout en vuelo por cuenta: cancelar los anteriores PRIMERO
        // devuelve su stock (si retenían la última unidad, el reintento del
        // propio usuario fallaría) y evita órdenes PENDING duplicadas.
        Account account = accountRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta no encontrada para el usuario"));
        for (Payment previous : paymentRepository.findByOrder_Account_IdAndStatus(
                account.getId(), PaymentStatus.CREATED)) {
            orderService.cancelOrderAndRestoreStock(previous.getOrder());
            previous.setStatus(PaymentStatus.CANCELLED);
            paymentRepository.save(previous);
        }

        // No notificamos al chat en la creación: la orden PayPal nace PENDING
        // y podría no pagarse. Se notifica al confirmar el pago (completePayment).
        Order order = orderService.createOrder(userId, request, OrderStatus.PENDING, false);

        BigDecimal amountBase = BigDecimal.valueOf(order.getAmount());
        // PayPal solo liquida en USD. Si la tienda ya opera en USD, se cobra
        // directo; si opera en COP, se convierte con TRM + margen cambiario.
        BigDecimal amountUsd;
        if ("USD".equalsIgnoreCase(storeCurrency)) {
            amountUsd = amountBase.setScale(2, RoundingMode.HALF_UP);
        } else {
            BigDecimal spreadFactor = BigDecimal.ONE.add(fxSpreadPercent.movePointLeft(2));
            amountUsd = amountBase
                    .divide(exchangeRateService.getCopPerUsd(), 4, RoundingMode.HALF_UP)
                    .multiply(spreadFactor)
                    .setScale(2, RoundingMode.HALF_UP);
        }
        if (amountUsd.compareTo(new BigDecimal("0.01")) < 0) {
            throw new IllegalArgumentException("El monto es demasiado bajo para procesar con PayPal");
        }

        String paypalOrderId = payPalService.createOrder(
                order.getId(), amountUsd, "Pedido #" + order.getId() + " - Kiogloss");

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setProvider(PROVIDER_PAYPAL);
        payment.setProviderOrderId(paypalOrderId);
        payment.setAmountBase(amountBase);
        payment.setBaseCurrency(storeCurrency);
        payment.setAmountCharged(amountUsd);
        payment.setChargedCurrency("USD");
        payment.setStatus(PaymentStatus.CREATED);
        paymentRepository.save(payment);

        return paypalOrderId;
    }

    /**
     * Paso 2: el cliente aprobó el pago en el popup. Capturamos contra PayPal
     * y SOLO si PayPal confirma estado y monto, la orden pasa a PROCESSING.
     */
    @Transactional
    public PaymentCaptureResponse capturePayPalOrder(Long userId, String paypalOrderId) {
        Payment payment = paymentRepository.findByProviderOrderId(paypalOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado: " + paypalOrderId));

        // Propiedad: solo el dueño de la orden puede capturar su pago
        if (!payment.getOrder().getAccount().getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Pago no encontrado: " + paypalOrderId);
        }

        // Idempotencia: si el webhook llegó primero, no capturamos dos veces
        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            return new PaymentCaptureResponse(payment.getOrder().getId(), "COMPLETED");
        }

        JsonNode result = payPalService.captureOrder(paypalOrderId);
        String status = result.path("status").asText();
        if (!"COMPLETED".equals(status)) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            throw new IllegalStateException("PayPal no completó el pago (estado: " + status + ")");
        }

        JsonNode capture = result.path("purchase_units").path(0)
                .path("payments").path("captures").path(0);
        String captureId = capture.path("id").asText(null);
        BigDecimal paidAmount = new BigDecimal(capture.path("amount").path("value").asText("0"));

        // El monto capturado DEBE coincidir con el que calculó el servidor
        if (paidAmount.compareTo(payment.getAmountCharged()) != 0) {
            log.error("Monto capturado {} no coincide con el esperado {} (payment {})",
                    paidAmount, payment.getAmountCharged(), payment.getId());
            throw new IllegalStateException("El monto capturado no coincide con el pedido");
        }

        completePayment(payment, captureId);
        return new PaymentCaptureResponse(payment.getOrder().getId(), "COMPLETED");
    }

    /**
     * El cliente cerró/canceló el popup de PayPal sin pagar. Esa orden de
     * PayPal ya no se puede retomar, así que cancelamos la orden local y
     * devolvemos el stock en el acto (en vez de dejarla PENDING colgada).
     */
    @Transactional
    public void cancelPayPalCheckout(Long userId, String paypalOrderId) {
        Payment payment = paymentRepository.findByProviderOrderId(paypalOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado: " + paypalOrderId));

        // Propiedad: solo el dueño puede cancelar su pago
        if (!payment.getOrder().getAccount().getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Pago no encontrado: " + paypalOrderId);
        }

        // Solo cancelamos pagos en vuelo: si ya está COMPLETED no se toca.
        if (payment.getStatus() != PaymentStatus.CREATED) {
            return;
        }

        orderService.cancelOrderAndRestoreStock(payment.getOrder());
        payment.setStatus(PaymentStatus.CANCELLED);
        paymentRepository.save(payment);
    }

    /**
     * Red de seguridad: PayPal nos avisa server-to-server aunque el cliente
     * haya cerrado la pestaña entre la aprobación y la captura.
     */
    @Transactional
    public void handleWebhookEvent(JsonNode event) {
        String eventType = event.path("event_type").asText();
        JsonNode resource = event.path("resource");

        switch (eventType) {
            case "PAYMENT.CAPTURE.COMPLETED" -> {
                String paypalOrderId = resource.path("supplementary_data")
                        .path("related_ids").path("order_id").asText(null);
                Optional<Payment> found = paypalOrderId != null
                        ? paymentRepository.findByProviderOrderId(paypalOrderId)
                        : Optional.empty();
                if (found.isEmpty()) {
                    // Fallback: custom_id lleva el ID de la orden local
                    String customId = resource.path("custom_id").asText(null);
                    if (customId != null) {
                        found = paymentRepository.findByOrder_Id(Long.valueOf(customId));
                    }
                }
                String captureId = resource.path("id").asText(null);
                found.ifPresentOrElse(
                        p -> completePayment(p, captureId),
                        () -> log.warn("Webhook CAPTURE.COMPLETED sin pago local asociado: {}", resource.path("id").asText()));
            }
            case "CHECKOUT.ORDER.APPROVED" -> {
                // El cliente aprobó pero nunca llamó a capture (cerró la pestaña):
                // capturamos nosotros para no dejar el pago en el limbo.
                String paypalOrderId = resource.path("id").asText();
                paymentRepository.findByProviderOrderId(paypalOrderId)
                        .filter(p -> p.getStatus() == PaymentStatus.CREATED)
                        .ifPresent(p -> {
                            try {
                                capturePayPalOrder(p.getOrder().getAccount().getUser().getId(), paypalOrderId);
                            } catch (Exception e) {
                                log.warn("Captura desde webhook falló para {}: {}", paypalOrderId, e.getMessage());
                            }
                        });
            }
            default -> log.debug("Webhook PayPal ignorado: {}", eventType);
        }
    }

    /**
     * Confirmación final (idempotente): pago COMPLETED, orden PROCESSING,
     * carrito del comprador limpio y notificación enviada.
     */
    @Transactional
    public void completePayment(Payment payment, String captureId) {
        if (payment.getStatus() == PaymentStatus.COMPLETED) return;

        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setProviderCaptureId(captureId);
        payment.setCompletedAt(LocalDateTime.now());
        paymentRepository.save(payment);

        Order order = payment.getOrder();
        order.setStatus(OrderStatus.PROCESSING);

        cartItemRepository.deleteByAccountId(order.getAccount().getId());
        notificationService.notifyOrderStatusChanged(
                order.getId(), order.getAccount().getUser().getId(), OrderStatus.PROCESSING);

        // Pago confirmado: si la entrega es digital o a convenir, abrir el chat.
        chatNotificationService.notifyDeliveryCoordination(order);
    }
}
