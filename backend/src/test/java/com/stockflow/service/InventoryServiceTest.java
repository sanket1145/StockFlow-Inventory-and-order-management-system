package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.stockflow.dto.StockMovementResponseDTO;
import com.stockflow.entity.Product;
import com.stockflow.entity.Role;
import com.stockflow.entity.StockMovement;
import com.stockflow.entity.User;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private UserRepository userRepository;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(
                productRepository, stockMovementRepository, userRepository);
    }

    @Test
    void adminCanAddStockAndCreatesMovement() {
        Product product = product(10);
        User admin = user("ADMIN");
        when(userRepository.findById(3L)).thenReturn(Optional.of(admin));
        when(productRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> {
            StockMovement movement = invocation.getArgument(0);
            movement.setMovementId(11L);
            movement.setCreatedAt(LocalDateTime.now());
            return movement;
        });

        StockMovementResponseDTO response = inventoryService.addStock(7L, 5, 3L, "Restock");

        assertEquals(15, product.getStockQuantity());
        assertEquals("IN", response.getMovementType());
        assertEquals(5, response.getQuantity());
        assertEquals("Restock", response.getRemarks());
        verify(stockMovementRepository).save(any(StockMovement.class));
    }

    @Test
    void staffCannotManuallyUpdateInventory() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(user("STAFF")));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> inventoryService.addStock(7L, 5, 3L, null));
    }

    @Test
    void rejectsOutOperationWhenStockIsInsufficient() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(user("ADMIN")));
        when(productRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(product(4)));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> inventoryService.removeStock(7L, 5, 3L, null));
    }

    @Test
    void adjustmentSetsAbsoluteStockAndRecordsDifference() {
        Product product = product(10);
        when(userRepository.findById(3L)).thenReturn(Optional.of(user("ADMIN")));
        when(productRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> {
            StockMovement movement = invocation.getArgument(0);
            movement.setCreatedAt(LocalDateTime.now());
            return movement;
        });

        Optional<StockMovementResponseDTO> result =
                inventoryService.adjustStock(7L, 6, 3L, "Counted stock");

        assertEquals(6, product.getStockQuantity());
        assertEquals("ADJUSTMENT", result.orElseThrow().getMovementType());
        assertEquals(4, result.orElseThrow().getQuantity());
        org.junit.jupiter.api.Assertions.assertTrue(
                result.orElseThrow().getRemarks().contains("decreased"));
    }

    @Test
    void unchangedAdjustmentDoesNotCreateMovement() {
        Product product = product(10);
        when(userRepository.findById(3L)).thenReturn(Optional.of(user("ADMIN")));
        when(productRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(product));

        Optional<StockMovementResponseDTO> result =
                inventoryService.adjustStock(7L, 10, 3L, null);

        assertFalse(result.isPresent());
        org.mockito.Mockito.verifyNoInteractions(stockMovementRepository);
    }

    @Test
    void rejectsMissingProduct() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(user("ADMIN")));
        when(productRepository.findByIdForUpdate(7L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> inventoryService.addStock(7L, 1, 3L, null));
    }

    private Product product(int quantity) {
        Product product = new Product();
        product.setProductId(7L);
        product.setProductCode("PRD-7");
        product.setProductName("Widget");
        product.setStockQuantity(quantity);
        product.setIsActive(true);
        return product;
    }

    private User user(String roleName) {
        Role role = new Role();
        role.setRoleName(roleName);
        User user = new User();
        user.setUserId(3L);
        user.setUsername("operator");
        user.setRole(role);
        return user;
    }
}
