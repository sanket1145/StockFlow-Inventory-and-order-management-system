package com.stockflow.backend.controller;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing the service health endpoint.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    /**
     * Returns a JSON response indicating that the StockFlow backend is running.
     *
     * @return HTTP 200 with service status metadata
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "StockFlow Backend",
                "message", "StockFlow backend is running",
                "timestamp", Instant.now().toString()
        ));
    }
}
