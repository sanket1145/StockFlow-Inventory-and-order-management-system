package com.stockflow.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class StockAdjustmentRequestDTO {

    @NotNull(message = "Product ID is required")
    @Positive(message = "Product ID must be positive")
    private Long productId;

    @NotNull(message = "New stock quantity is required")
    @PositiveOrZero(message = "New stock quantity must be zero or greater")
    private Integer newStockQuantity;

    @Size(max = 300, message = "Remarks must not exceed 300 characters")
    private String remarks;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getNewStockQuantity() {
        return newStockQuantity;
    }

    public void setNewStockQuantity(Integer newStockQuantity) {
        this.newStockQuantity = newStockQuantity;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
