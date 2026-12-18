package com.stockflow.service;

import com.stockflow.dto.StockMovementResponseDTO;
import com.stockflow.entity.Order;
import com.stockflow.entity.Product;
import com.stockflow.entity.StockMovement;
import com.stockflow.entity.User;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;

    public InventoryService(
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            UserRepository userRepository) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Integer getCurrentStock(Long productId) {
        return findProduct(productId).getStockQuantity();
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponseDTO> getStockMovementHistory(Long productId) {
        findProduct(productId);
        return stockMovementRepository.findByProduct_ProductIdOrderByCreatedAtDesc(productId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public StockMovementResponseDTO addStock(
            Long productId, Integer quantity, Long responsibleUserId, String remarks) {
        validatePositiveQuantity(quantity);
        validateRemarks(remarks);
        User user = requireAdministrator(responsibleUserId);
        Product product = findActiveProductForUpdate(productId);
        int updatedStock;
        try {
            updatedStock = Math.addExact(product.getStockQuantity(), quantity);
        } catch (ArithmeticException ex) {
            throw new BusinessRuleViolationException("Stock quantity exceeds the supported range");
        }

        product.setStockQuantity(updatedStock);
        productRepository.save(product);
        return toResponse(saveMovement(product, user, null, "IN", quantity, remarks));
    }

    @Transactional
    public StockMovementResponseDTO removeStock(
            Long productId, Integer quantity, Long responsibleUserId, String remarks) {
        validatePositiveQuantity(quantity);
        validateRemarks(remarks);
        User user = requireAdministrator(responsibleUserId);
        Product product = findActiveProductForUpdate(productId);
        if (quantity > product.getStockQuantity()) {
            throw new BusinessRuleViolationException("Insufficient stock for this operation");
        }

        product.setStockQuantity(product.getStockQuantity() - quantity);
        productRepository.save(product);
        return toResponse(saveMovement(product, user, null, "OUT", quantity, remarks));
    }

    @Transactional
    public Optional<StockMovementResponseDTO> adjustStock(
            Long productId, Integer newStockQuantity, Long responsibleUserId, String remarks) {
        if (newStockQuantity == null || newStockQuantity < 0) {
            throw new BusinessRuleViolationException("Adjusted stock must be zero or greater");
        }
        validateRemarks(remarks);
        User user = requireAdministrator(responsibleUserId);
        Product product = findActiveProductForUpdate(productId);
        int currentStock = product.getStockQuantity();
        if (currentStock == newStockQuantity) {
            return Optional.empty();
        }

        String direction = newStockQuantity > currentStock ? "increased" : "decreased";
        int difference = Math.abs(newStockQuantity - currentStock);
        product.setStockQuantity(newStockQuantity);
        productRepository.save(product);

        String adjustmentRemarks = "Adjustment " + direction + " stock from "
                + currentStock + " to " + newStockQuantity;
        if (remarks != null && !remarks.isBlank()) {
            adjustmentRemarks += ": " + remarks;
        }
        return Optional.of(toResponse(saveMovement(
                product, user, null, "ADJUSTMENT", difference, adjustmentRemarks)));
    }

    private User requireAdministrator(Long userId) {
        if (userId == null) {
            throw new BusinessRuleViolationException("A responsible user is required");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        String roleName = user.getRole() == null ? "" : user.getRole().getRoleName();
        if (!"ADMIN".equals(roleName == null ? "" : roleName.toUpperCase(Locale.ROOT))) {
            throw new BusinessRuleViolationException("Only ADMIN users can manually update inventory");
        }
        return user;
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
    }

    private Product findActiveProductForUpdate(Long productId) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new BusinessRuleViolationException("Inactive products cannot have inventory changes");
        }
        if (product.getStockQuantity() == null || product.getStockQuantity() < 0) {
            throw new BusinessRuleViolationException("Product has an invalid stock quantity");
        }
        return product;
    }

    private void validatePositiveQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new BusinessRuleViolationException("Quantity must be greater than zero");
        }
    }

    private void validateRemarks(String remarks) {
        if (remarks != null && remarks.length() > 300) {
            throw new BusinessRuleViolationException("Remarks must not exceed 300 characters");
        }
    }

    private StockMovement saveMovement(
            Product product, User user, Order order,
            String movementType, int quantity, String remarks) {
        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setUser(user);
        movement.setOrder(order);
        movement.setMovementType(movementType);
        movement.setQuantity(quantity);
        movement.setRemarks(remarks);
        return stockMovementRepository.save(movement);
    }

    private StockMovementResponseDTO toResponse(StockMovement movement) {
        StockMovementResponseDTO response = new StockMovementResponseDTO();
        response.setMovementId(movement.getMovementId());
        response.setProductId(movement.getProduct().getProductId());
        response.setProductCode(movement.getProduct().getProductCode());
        response.setProductName(movement.getProduct().getProductName());
        response.setUserId(movement.getUser().getUserId());
        response.setUsername(movement.getUser().getUsername());
        if (movement.getOrder() != null) {
            response.setOrderId(movement.getOrder().getOrderId());
            response.setOrderNumber(movement.getOrder().getOrderNumber());
        }
        response.setMovementType(movement.getMovementType());
        response.setQuantity(movement.getQuantity());
        response.setRemarks(movement.getRemarks());
        response.setCreatedAt(movement.getCreatedAt());
        return response;
    }
}
