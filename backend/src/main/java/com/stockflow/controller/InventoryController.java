package com.stockflow.controller;

import com.stockflow.dto.StockAdjustmentRequestDTO;
import com.stockflow.dto.StockChangeRequestDTO;
import com.stockflow.dto.StockMovementResponseDTO;
import com.stockflow.security.JwtPrincipalUtil;
import com.stockflow.service.InventoryService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/products/{productId}")
    public ResponseEntity<Integer> getCurrentStock(@PathVariable Long productId) {
        return ResponseEntity.ok(inventoryService.getCurrentStock(productId));
    }

    @GetMapping("/products/{productId}/movements")
    public ResponseEntity<List<StockMovementResponseDTO>> getStockMovementHistory(
            @PathVariable Long productId) {
        return ResponseEntity.ok(inventoryService.getStockMovementHistory(productId));
    }

    @PostMapping("/stock-in")
    public ResponseEntity<StockMovementResponseDTO> addStock(
            @Valid @RequestBody StockChangeRequestDTO request,
            @AuthenticationPrincipal Jwt principal) {
        StockMovementResponseDTO response = inventoryService.addStock(
                request.getProductId(), request.getQuantity(),
                JwtPrincipalUtil.getUserId(principal), request.getRemarks());
        return createdMovement(response);
    }

    @PostMapping("/stock-out")
    public ResponseEntity<StockMovementResponseDTO> removeStock(
            @Valid @RequestBody StockChangeRequestDTO request,
            @AuthenticationPrincipal Jwt principal) {
        StockMovementResponseDTO response = inventoryService.removeStock(
                request.getProductId(), request.getQuantity(),
                JwtPrincipalUtil.getUserId(principal), request.getRemarks());
        return createdMovement(response);
    }

    @PostMapping("/adjustment")
    public ResponseEntity<StockMovementResponseDTO> adjustStock(
            @Valid @RequestBody StockAdjustmentRequestDTO request,
            @AuthenticationPrincipal Jwt principal) {
        Optional<StockMovementResponseDTO> response = inventoryService.adjustStock(
                request.getProductId(), request.getNewStockQuantity(),
                JwtPrincipalUtil.getUserId(principal), request.getRemarks());
        return response.map(this::createdMovement)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    private ResponseEntity<StockMovementResponseDTO> createdMovement(
            StockMovementResponseDTO response) {
        URI location = URI.create(
                "/api/v1/inventory/products/" + response.getProductId() + "/movements");
        return ResponseEntity.created(location).body(response);
    }
}
