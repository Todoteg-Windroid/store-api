package com.todoteg.controller;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.todoteg.model.DeliveryMethod;

/**
 * Configuración pública de la tienda que el frontend necesita para
 * renderizarse (moneda, marca, formas de entrega). Es pública: no
 * expone nada sensible.
 */
@RestController
public class StoreConfigController {

    @Value("${store.currency}")
    private String currency;

    @Value("${store.delivery-methods}")
    private String deliveryMethodsConfig;

    @Value("${paypal.brand-name}")
    private String brandName;

    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        // Cada método viaja con su código y su etiqueta para mostrar en el checkout.
        List<Map<String, Object>> deliveryMethods = Arrays.stream(deliveryMethodsConfig.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(DeliveryMethod::fromString)
                .map(m -> {
                    Map<String, Object> dto = new LinkedHashMap<>();
                    dto.put("code", m.name());
                    dto.put("label", m.getDescription());
                    dto.put("requiresAddress", m.requiresAddress());
                    return dto;
                })
                .collect(Collectors.toList());

        Map<String, Object> config = new LinkedHashMap<>();
        config.put("currency", currency);
        config.put("brandName", brandName);
        config.put("deliveryMethods", deliveryMethods);
        return ResponseEntity.ok(config);
    }
}
