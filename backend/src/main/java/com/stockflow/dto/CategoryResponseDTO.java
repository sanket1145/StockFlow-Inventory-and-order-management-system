package com.stockflow.dto;

import java.time.LocalDateTime;

/**
 * Response DTO representing a product category.
 */
public class CategoryResponseDTO {

    private Long categoryId;
    private String categoryName;
    private String description;
    private LocalDateTime createdAt;

    public CategoryResponseDTO() {
    }

    public CategoryResponseDTO(Long categoryId, String categoryName, String description, LocalDateTime createdAt) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.description = description;
        this.createdAt = createdAt;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
