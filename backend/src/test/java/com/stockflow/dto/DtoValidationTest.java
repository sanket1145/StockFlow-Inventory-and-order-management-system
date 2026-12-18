package com.stockflow.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DtoValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDownValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    void validProductRequestPassesValidation() {
        ProductRequestDTO dto = new ProductRequestDTO();
        dto.setProductCode("PRD-1001");
        dto.setProductName("Wireless Barcode Scanner");
        dto.setDescription("USB 2D barcode scanner for warehouse operations");
        dto.setPrice(new BigDecimal("49.99"));
        dto.setStockQuantity(25);
        dto.setReorderLevel(5);
        dto.setCategoryId(1L);
        dto.setIsActive(true);

        Set<ConstraintViolation<ProductRequestDTO>> violations = validator.validate(dto);
        assertTrue(violations.isEmpty(), "Expected no validation errors for valid product DTO");
    }

    @Test
    void invalidProductRequestValuesFailValidation() {
        ProductRequestDTO dto = new ProductRequestDTO();
        dto.setProductCode("PRD-1002");
        dto.setProductName("Faulty Product");
        dto.setPrice(new BigDecimal("-5.00"));
        dto.setStockQuantity(-3);
        dto.setReorderLevel(-1);
        dto.setCategoryId(0L);

        Set<ConstraintViolation<ProductRequestDTO>> violations = validator.validate(dto);
        Set<String> invalidFields = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertTrue(invalidFields.contains("price"));
        assertTrue(invalidFields.contains("stockQuantity"));
        assertTrue(invalidFields.contains("reorderLevel"));
        assertTrue(invalidFields.contains("categoryId"));
    }

    @Test
    void missingRequiredProductFieldsFailValidation() {
        ProductRequestDTO dto = new ProductRequestDTO();

        Set<ConstraintViolation<ProductRequestDTO>> violations = validator.validate(dto);
        Set<String> invalidFields = violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(
                Set.of("productCode", "productName", "price", "stockQuantity", "categoryId"),
                invalidFields);
    }

    @Test
    void userRequestValidationAndResponseExcludesPassword() {
        UserRequestDTO dto = new UserRequestDTO();
        dto.setUsername(" ");
        dto.setEmail("not-an-email");
        dto.setPassword("123");
        dto.setRoleId(null);

        Set<String> invalidFields = validator.validate(dto).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of("username", "email", "password", "roleId"), invalidFields);

        boolean hasPasswordField = Arrays.stream(UserResponseDTO.class.getDeclaredFields())
                .map(Field::getName)
                .anyMatch(name -> name.toLowerCase().contains("password"));
        assertFalse(hasPasswordField, "UserResponseDTO must never expose password fields");
    }

    @Test
    void customerRequestValidationChecksEmailAndRequiredName() {
        CustomerRequestDTO validDto = new CustomerRequestDTO();
        validDto.setCustomerName("Acme Retail");
        assertTrue(validator.validate(validDto).isEmpty());

        CustomerRequestDTO invalidDto = new CustomerRequestDTO();
        invalidDto.setCustomerName("");
        invalidDto.setEmail("invalid-email");

        Set<String> invalidFields = validator.validate(invalidDto).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of("customerName", "email"), invalidFields);
    }

    @Test
    void orderRequestValidatesNestedOrderItemsAndStatus() {
        OrderItemRequestDTO invalidItem = new OrderItemRequestDTO(1L, 0);
        OrderRequestDTO invalidOrder = new OrderRequestDTO();
        invalidOrder.setCustomerId(1L);
        invalidOrder.setCreatedByUserId(1L);
        invalidOrder.setStatus("SHIPPED");
        invalidOrder.setItems(List.of(invalidItem));

        Set<String> invalidFields = validator.validate(invalidOrder).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertTrue(invalidFields.contains("status"));
        assertTrue(invalidFields.contains("items[0].quantity"));

        OrderRequestDTO emptyItemsOrder = new OrderRequestDTO();
        emptyItemsOrder.setCustomerId(1L);
        emptyItemsOrder.setCreatedByUserId(1L);
        Set<String> emptyViolations = validator.validate(emptyItemsOrder).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(emptyViolations.contains("items"));
    }

    @Test
    void stockMovementRequestValidatesMovementTypeAndPositiveQuantity() {
        StockMovementRequestDTO validDto = new StockMovementRequestDTO();
        validDto.setProductId(1L);
        validDto.setUserId(1L);
        validDto.setMovementType("IN");
        validDto.setQuantity(10);
        assertTrue(validator.validate(validDto).isEmpty());

        StockMovementRequestDTO invalidDto = new StockMovementRequestDTO();
        invalidDto.setProductId(1L);
        invalidDto.setUserId(1L);
        invalidDto.setMovementType("RETURN");
        invalidDto.setQuantity(0);

        Set<String> invalidFields = validator.validate(invalidDto).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of("movementType", "quantity"), invalidFields);
    }

    @Test
    void categoryRoleAndLoginRequestValidation() {
        assertFalse(validator.validate(new CategoryRequestDTO("", null)).isEmpty());
        assertTrue(validator.validate(new CategoryRequestDTO("Electronics", "Hardware items")).isEmpty());

        assertFalse(validator.validate(new RoleRequestDTO(" ")).isEmpty());
        assertTrue(validator.validate(new RoleRequestDTO("MANAGER")).isEmpty());

        assertFalse(validator.validate(new LoginRequestDTO("", "")).isEmpty());
        assertTrue(validator.validate(new LoginRequestDTO("admin", "secret")).isEmpty());
    }
}
