package com.todoteg.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

/**
 * Cliente REST contra la API de PayPal (Orders v2).
 * Solo habla con PayPal: la lógica de negocio (órdenes locales,
 * stock, carrito) vive en PaymentService.
 */
@Service
@Slf4j
public class PayPalService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String clientId;
    private final String clientSecret;
    private final String webhookId;
    private final String brandName;

    /** Token OAuth cacheado hasta su expiración (PayPal los emite por ~9 horas). */
    private String cachedToken;
    private Instant tokenExpiresAt = Instant.EPOCH;

    public PayPalService(
            @Value("${paypal.base-url}") String baseUrl,
            @Value("${paypal.client-id}") String clientId,
            @Value("${paypal.client-secret}") String clientSecret,
            @Value("${paypal.webhook-id}") String webhookId,
            @Value("${paypal.brand-name}") String brandName,
            ObjectMapper objectMapper) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.webhookId = webhookId;
        this.brandName = brandName;
        this.objectMapper = objectMapper;
    }

    private synchronized String getAccessToken() {
        if (cachedToken != null && Instant.now().isBefore(tokenExpiresAt)) {
            return cachedToken;
        }
        JsonNode response = restClient.post()
                .uri("/v1/oauth2/token")
                .headers(h -> h.setBasicAuth(clientId, clientSecret))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body("grant_type=client_credentials")
                .retrieve()
                .body(JsonNode.class);

        cachedToken = response.get("access_token").asText();
        // Renovar 60s antes de la expiración real para evitar usar un token vencido
        long expiresIn = response.get("expires_in").asLong();
        tokenExpiresAt = Instant.now().plusSeconds(expiresIn - 60);
        return cachedToken;
    }

    /**
     * Crea la orden en PayPal con el monto calculado por el servidor.
     * @param localOrderId se envía como custom_id para poder correlacionar
     *                     la orden local cuando llegue el webhook.
     * @return el PayPal Order ID que el SDK de JS usa para abrir el popup.
     */
    public String createOrder(Long localOrderId, BigDecimal usdAmount, String description) {
        Map<String, Object> body = Map.of(
                "intent", "CAPTURE",
                "purchase_units", new Object[]{Map.of(
                        "reference_id", String.valueOf(localOrderId),
                        "custom_id", String.valueOf(localOrderId),
                        "description", description,
                        "amount", Map.of(
                                "currency_code", "USD",
                                "value", usdAmount.toPlainString()
                        )
                )},
                "application_context", Map.of(
                        "brand_name", brandName,
                        "shipping_preference", "NO_SHIPPING"
                )
        );

        JsonNode response = restClient.post()
                .uri("/v2/checkout/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);

        return response.get("id").asText();
    }

    /**
     * Captura (cobra de verdad) una orden aprobada por el cliente.
     * Devuelve la respuesta completa para que PaymentService verifique
     * estado y monto antes de dar la orden por pagada.
     */
    public JsonNode captureOrder(String paypalOrderId) {
        return restClient.post()
                .uri("/v2/checkout/orders/{id}/capture", paypalOrderId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class);
    }

    /**
     * Verifica con PayPal que el webhook recibido realmente lo firmó PayPal
     * y no un atacante haciendo POST a nuestro endpoint público.
     */
    public boolean verifyWebhookSignature(HttpHeaders headers, String rawBody) {
        if (webhookId == null || webhookId.isBlank()) {
            log.warn("paypal.webhook-id no configurado: se rechaza el webhook");
            return false;
        }
        try {
            Map<String, Object> body = Map.of(
                    "auth_algo", headerOrEmpty(headers, "paypal-auth-algo"),
                    "cert_url", headerOrEmpty(headers, "paypal-cert-url"),
                    "transmission_id", headerOrEmpty(headers, "paypal-transmission-id"),
                    "transmission_sig", headerOrEmpty(headers, "paypal-transmission-sig"),
                    "transmission_time", headerOrEmpty(headers, "paypal-transmission-time"),
                    "webhook_id", webhookId,
                    "webhook_event", objectMapper.readTree(rawBody)
            );

            JsonNode response = restClient.post()
                    .uri("/v1/notification/verify-webhook-signature")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + getAccessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            return "SUCCESS".equals(response.path("verification_status").asText());
        } catch (Exception e) {
            log.error("Error verificando firma de webhook PayPal", e);
            return false;
        }
    }

    private String headerOrEmpty(HttpHeaders headers, String name) {
        String value = headers.getFirst(name);
        return value != null ? value : "";
    }
}
