package com.todoteg.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.todoteg.model.DeliveryMethod;
import com.todoteg.model.Order;

import lombok.extern.slf4j.Slf4j;

/**
 * Avisa al servicio de chat (otro microservicio) para abrir la conversación
 * de coordinación cuando una orden lo necesita: entregas digitales o
 * "acordar por chat". Es best-effort: si el chat está caído, la orden NO falla.
 */
@Service
@Slf4j
public class ChatNotificationService {

    private final RestClient restClient;
    private final String internalToken;
    private final String storeEmail;

    public ChatNotificationService(
            @Value("${chat.base-url}") String baseUrl,
            @Value("${chat.internal.token:}") String internalToken,
            @Value("${chat.store-email}") String storeEmail) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.internalToken = internalToken;
        this.storeEmail = storeEmail;
    }

    /**
     * Postea el mensaje de coordinación si la orden lo requiere.
     * SHIPPING y PICKUP no coordinan por chat, así que se ignoran.
     */
    public void notifyDeliveryCoordination(Order order) {
        DeliveryMethod method = order.getDeliveryMethod();
        boolean isDigital = method == null;              // sin entrega física
        boolean toArrange = method == DeliveryMethod.TO_ARRANGE;
        if (!isDigital && !toArrange) {
            return;
        }

        String email = order.getAccount().getUser().getEmail();
        if (email == null || email.isBlank()) {
            log.warn("Orden {} sin email de comprador: no se envía mensaje de chat", order.getId());
            return;
        }

        String content = isDigital
                ? "¡Hola! Sobre tu pedido #" + order.getId()
                    + ": coordinemos por acá el acceso a tu compra. 🛍️"
                : "¡Hola! Sobre tu pedido #" + order.getId()
                    + ": coordinemos por acá el lugar y la fecha de entrega. 📦";

        try {
            restClient.post()
                    .uri("/internal/system-message")
                    .header("X-Internal-Token", internalToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("recipient", email, "content", content))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            // El chat es un canal auxiliar: su caída no debe tumbar la orden.
            log.warn("No se pudo enviar el mensaje de coordinación al chat para la orden {}: {}",
                    order.getId(), e.getMessage());
        }
    }
}
