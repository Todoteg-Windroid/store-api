package com.todoteg.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Configuración pública de la tienda que el frontend necesita para
 * renderizarse (moneda, marca). Es pública: no expone nada sensible.
 */
@RestController
public class StoreConfigController {

    @Value("${store.currency}")
    private String currency;

    @Value("${paypal.brand-name}")
    private String brandName;

    @GetMapping("/config")
    public ResponseEntity<Map<String, String>> getConfig() {
        return ResponseEntity.ok(Map.of(
                "currency", currency,
                "brandName", brandName
        ));
    }
}
