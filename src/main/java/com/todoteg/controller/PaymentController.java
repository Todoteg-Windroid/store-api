package com.todoteg.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.todoteg.dto.OrderCreateRequest;
import com.todoteg.dto.PayPalOrderResponse;
import com.todoteg.dto.PaymentCaptureResponse;
import com.todoteg.model.UserProfile;
import com.todoteg.service.PayPalService;
import com.todoteg.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;
    private final PayPalService payPalService;
    private final ObjectMapper objectMapper;

    /**
     * POST /user/payments/paypal - Paso 1 del checkout.
     * Crea la orden local (monto calculado en servidor) y su espejo en PayPal.
     */
    @PostMapping("/user/payments/paypal")
    public ResponseEntity<PayPalOrderResponse> createPayPalOrder(
            Authentication authentication,
            @Valid @RequestBody OrderCreateRequest request) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        String paypalOrderId = paymentService.createPayPalCheckout(user.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new PayPalOrderResponse(paypalOrderId));
    }

    /**
     * POST /user/payments/paypal/{paypalOrderId}/capture - Paso 2.
     * Captura el pago aprobado y, si PayPal lo confirma, la orden pasa a PROCESSING.
     */
    @PostMapping("/user/payments/paypal/{paypalOrderId}/capture")
    public ResponseEntity<PaymentCaptureResponse> capturePayPalOrder(
            Authentication authentication,
            @PathVariable String paypalOrderId) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.capturePayPalOrder(user.getId(), paypalOrderId));
    }

    /**
     * POST /user/payments/paypal/{paypalOrderId}/cancel - El cliente cerró el
     * popup sin pagar. Cancela la orden y devuelve el stock.
     */
    @PostMapping("/user/payments/paypal/{paypalOrderId}/cancel")
    public ResponseEntity<Void> cancelPayPalOrder(
            Authentication authentication,
            @PathVariable String paypalOrderId) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        paymentService.cancelPayPalCheckout(user.getId(), paypalOrderId);
        return ResponseEntity.noContent().build();
    }

    /**
     * POST /payments/paypal/webhook - Notificaciones server-to-server de PayPal.
     * Público (PayPal no tiene nuestro JWT), pero cada evento se valida
     * contra la API de verificación de firmas antes de procesarse.
     */
    @PostMapping("/payments/paypal/webhook")
    public ResponseEntity<Void> payPalWebhook(
            @RequestHeader HttpHeaders headers,
            @RequestBody String rawBody) {
        if (!payPalService.verifyWebhookSignature(headers, rawBody)) {
            log.warn("Webhook PayPal con firma inválida rechazado");
            return ResponseEntity.badRequest().build();
        }
        try {
            JsonNode event = objectMapper.readTree(rawBody);
            paymentService.handleWebhookEvent(event);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            // 500 => PayPal reintenta la entrega automáticamente
            log.error("Error procesando webhook PayPal", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
