package com.stockflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

/**
 * Request DTO for creating an order with nested order items.
 */
public class OrderRequestDTO {

    @NotNull(message = "Customer ID is required")
    @Positive(message = "Customer ID must be positive")
    private Long customerId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long createdByUserId;

    @Pattern(
        regexp = "PENDING|CONFIRMED|CANCELLED",
        message = "Status must be PENDING, CONFIRMED, or CANCELLED"
    )
    private String status = "CONFIRMED";

    @NotEmpty(message = "Order must contain at least one item")
    private List<@Valid OrderItemRequestDTO> items = new ArrayList<>();

    public OrderRequestDTO() {
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(Long createdByUserId) {
        this.createdByUserId = createdByUserId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<OrderItemRequestDTO> getItems() {
        return items;
    }

    public void setItems(List<OrderItemRequestDTO> items) {
        this.items = items;
    }
}
