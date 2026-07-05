package com.todoteg.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;

import lombok.extern.slf4j.Slf4j;

/**
 * TRM oficial (COP por USD) desde el dataset abierto de la
 * Superintendencia Financiera en datos.gov.co. Sin API key.
 * Se cachea unas horas: la TRM se certifica una vez por día hábil.
 */
@Service
@Slf4j
public class ExchangeRateService {

    private static final String TRM_DATASET_PATH = "/resource/32sa-8pi3.json";
    private static final Duration CACHE_TTL = Duration.ofHours(6);

    private final RestClient restClient = RestClient.builder()
            .baseUrl("https://www.datos.gov.co")
            .build();

    /** Tasa de respaldo (paypal.cop-per-usd) si la API no responde y no hay cache. */
    private final BigDecimal fallbackRate;

    private BigDecimal cachedRate;
    private Instant cacheExpiresAt = Instant.EPOCH;

    public ExchangeRateService(@Value("${paypal.cop-per-usd}") BigDecimal fallbackRate) {
        this.fallbackRate = fallbackRate;
    }

    public synchronized BigDecimal getCopPerUsd() {
        if (cachedRate != null && Instant.now().isBefore(cacheExpiresAt)) {
            return cachedRate;
        }
        try {
            // Última TRM vigente: ordenar por vigencia descendente y traer 1
            JsonNode response = restClient.get()
                    .uri(uri -> uri.path(TRM_DATASET_PATH)
                            .queryParam("$order", "vigenciahasta DESC")
                            .queryParam("$limit", "1")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            BigDecimal rate = new BigDecimal(response.get(0).get("valor").asText());
            if (rate.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException("TRM inválida: " + rate);
            }
            cachedRate = rate;
            cacheExpiresAt = Instant.now().plus(CACHE_TTL);
            log.info("TRM actualizada: {} COP/USD", rate);
            return rate;
        } catch (Exception e) {
            log.warn("No se pudo obtener la TRM, usando {} : {}",
                    cachedRate != null ? "última conocida" : "tasa de respaldo", e.getMessage());
            return cachedRate != null ? cachedRate : fallbackRate;
        }
    }
}
