package com.stockflow.service;

import com.stockflow.dto.ProductRequestDTO;
import com.stockflow.dto.ProductResponseDTO;
import com.stockflow.entity.Category;
import com.stockflow.entity.Product;
import com.stockflow.entity.StockMovement;
import com.stockflow.entity.User;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CategoryRepository;
import com.stockflow.repository.OrderItemRepository;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderItemRepository orderItemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            OrderItemRepository orderItemRepository,
            StockMovementRepository stockMovementRepository,
            UserRepository userRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderItemRepository = orderItemRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProductResponseDTO createProduct(ProductRequestDTO request) {
        return createProduct(request, null);
    }

    @Transactional
    public ProductResponseDTO createProduct(ProductRequestDTO request, Long responsibleUserId) {
        validateProductFields(request);
        if (productRepository.existsByProductCode(request.getProductCode())) {
            throw new BusinessRuleViolationException("Product code is already in use");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category", "id", request.getCategoryId()));

        int initialStock = request.getStockQuantity();
        User responsibleUser = null;
        if (initialStock > 0) {
            if (responsibleUserId == null) {
                throw new BusinessRuleViolationException(
                        "A responsible user is required when creating a product with initial stock");
            }
            responsibleUser = userRepository.findById(responsibleUserId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "User", "id", responsibleUserId));
        }

        Product product = new Product();
        applyRequest(product, request, category);
        product.setStockQuantity(initialStock);
        Product savedProduct = productRepository.save(product);

        if (initialStock > 0) {
            StockMovement movement = new StockMovement();
            movement.setProduct(savedProduct);
            movement.setUser(responsibleUser);
            movement.setMovementType("IN");
            movement.setQuantity(initialStock);
            movement.setRemarks("Initial stock during product creation");
            stockMovementRepository.save(movement);
        }

        return toResponse(savedProduct);
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDTO> getAllProducts() {
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProductResponseDTO getProductById(Long productId) {
        return toResponse(findProduct(productId));
    }

    @Transactional
    public ProductResponseDTO updateProduct(Long productId, ProductRequestDTO request) {
        validateProductFields(request);
        Product product = findProduct(productId);
        if (productRepository.existsByProductCodeAndProductIdNot(
                request.getProductCode(), productId)) {
            throw new BusinessRuleViolationException("Product code is already in use");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category", "id", request.getCategoryId()));

        applyRequest(product, request, category);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long productId) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        boolean hasOrderHistory = orderItemRepository.existsByProduct_ProductId(productId);
        boolean hasMovementHistory = stockMovementRepository.existsByProduct_ProductId(productId);

        if (hasOrderHistory || hasMovementHistory) {
            product.setIsActive(false);
            productRepository.save(product);
        } else {
            productRepository.delete(product);
        }
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDTO> getProductsByCategory(Long categoryId) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException("Category", "id", categoryId);
        }
        return productRepository.findByCategory_CategoryId(categoryId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDTO> searchProducts(String searchText) {
        if (searchText == null || searchText.isBlank()) {
            return getAllProducts();
        }
        String query = searchText.trim();
        return productRepository
                .findByProductNameContainingIgnoreCaseOrProductCodeContainingIgnoreCase(query, query)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
    }

    private void validateProductFields(ProductRequestDTO request) {
        if (request.getProductCode() == null || request.getProductCode().isBlank()) {
            throw new BusinessRuleViolationException("Product code is required");
        }
        if (request.getProductName() == null || request.getProductName().isBlank()) {
            throw new BusinessRuleViolationException("Product name is required");
        }
        if (request.getPrice() == null || request.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleViolationException("Product price cannot be negative or missing");
        }
        if (request.getStockQuantity() == null || request.getStockQuantity() < 0) {
            throw new BusinessRuleViolationException("Product stock cannot be negative or missing");
        }
        if (request.getReorderLevel() != null && request.getReorderLevel() < 0) {
            throw new BusinessRuleViolationException("Reorder level cannot be negative");
        }
        if (request.getCategoryId() == null) {
            throw new BusinessRuleViolationException("Category ID is required");
        }
    }

    private void applyRequest(Product product, ProductRequestDTO request, Category category) {
        product.setProductCode(request.getProductCode());
        product.setProductName(request.getProductName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        if (request.getReorderLevel() != null) {
            product.setReorderLevel(request.getReorderLevel());
        }
        product.setCategory(category);
        if (request.getIsActive() != null) {
            product.setIsActive(request.getIsActive());
        }
    }

    private ProductResponseDTO toResponse(Product product) {
        ProductResponseDTO response = new ProductResponseDTO();
        response.setProductId(product.getProductId());
        response.setProductCode(product.getProductCode());
        response.setProductName(product.getProductName());
        response.setDescription(product.getDescription());
        response.setPrice(product.getPrice());
        response.setStockQuantity(product.getStockQuantity());
        response.setReorderLevel(product.getReorderLevel());
        response.setCategoryId(product.getCategory().getCategoryId());
        response.setCategoryName(product.getCategory().getCategoryName());
        response.setIsActive(product.getIsActive());
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());
        return response;
    }
}
