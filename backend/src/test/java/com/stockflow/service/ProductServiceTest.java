package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.stockflow.dto.ProductRequestDTO;
import com.stockflow.dto.ProductResponseDTO;
import com.stockflow.entity.Category;
import com.stockflow.entity.Product;
import com.stockflow.entity.User;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CategoryRepository;
import com.stockflow.repository.OrderItemRepository;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private UserRepository userRepository;

    private ProductService productService;
    private Category category;

    @BeforeEach
    void setUp() {
        productService = new ProductService(
                productRepository,
                categoryRepository,
                orderItemRepository,
                stockMovementRepository,
                userRepository);
        category = new Category();
        category.setCategoryId(2L);
        category.setCategoryName("Hardware");
    }

    @Test
    void createsProductAndReturnsDto() {
        ProductRequestDTO request = request(0);
        when(productRepository.existsByProductCode("PRD-1")).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setProductId(7L);
            product.setCreatedAt(LocalDateTime.now());
            product.setUpdatedAt(product.getCreatedAt());
            return product;
        });

        ProductResponseDTO response = productService.createProduct(request);

        assertEquals(7L, response.getProductId());
        assertEquals("Widget", response.getProductName());
        assertEquals(2L, response.getCategoryId());
        assertEquals("Hardware", response.getCategoryName());
        assertEquals(0, response.getStockQuantity());
    }

    @Test
    void rejectsDuplicateProductCode() {
        when(productRepository.existsByProductCode("PRD-1")).thenReturn(true);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> productService.createProduct(request(0)));
    }

    @Test
    void rejectsMissingCategory() {
        when(productRepository.existsByProductCode("PRD-1")).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.createProduct(request(0)));
    }

    @Test
    void rejectsMissingProduct() {
        when(productRepository.findById(22L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.getProductById(22L));
    }

    @Test
    void deactivatesProductWhenOrderHistoryExists() {
        Product product = product(7L, 15);
        when(productRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(product));
        when(orderItemRepository.existsByProduct_ProductId(7L)).thenReturn(true);
        when(stockMovementRepository.existsByProduct_ProductId(7L)).thenReturn(false);
        when(productRepository.save(product)).thenReturn(product);

        productService.deleteProduct(7L);

        assertFalse(product.getIsActive());
        verify(productRepository).save(product);
    }

    @Test
    void updateDoesNotChangeStockQuantity() {
        Product product = product(7L, 15);
        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(productRepository.existsByProductCodeAndProductIdNot("PRD-1", 7L)).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(productRepository.save(product)).thenReturn(product);

        ProductResponseDTO response = productService.updateProduct(7L, request(99));

        assertEquals(15, response.getStockQuantity());
    }

    @Test
    void recordsInitialStockWhenResponsibleUserIsProvided() {
        ProductRequestDTO request = request(8);
        User user = new User();
        user.setUserId(3L);
        when(productRepository.existsByProductCode("PRD-1")).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setProductId(7L);
            product.setCreatedAt(LocalDateTime.now());
            product.setUpdatedAt(product.getCreatedAt());
            return product;
        });

        ProductResponseDTO response = productService.createProduct(request, 3L);

        assertEquals(8, response.getStockQuantity());
        verify(stockMovementRepository).save(any());
    }

    private ProductRequestDTO request(int stockQuantity) {
        ProductRequestDTO request = new ProductRequestDTO();
        request.setProductCode("PRD-1");
        request.setProductName("Widget");
        request.setDescription("A useful widget");
        request.setPrice(new BigDecimal("12.50"));
        request.setStockQuantity(stockQuantity);
        request.setReorderLevel(2);
        request.setCategoryId(2L);
        request.setIsActive(true);
        return request;
    }

    private Product product(Long id, int stockQuantity) {
        Product product = new Product();
        product.setProductId(id);
        product.setProductCode("PRD-1");
        product.setProductName("Widget");
        product.setPrice(new BigDecimal("12.50"));
        product.setStockQuantity(stockQuantity);
        product.setReorderLevel(2);
        product.setCategory(category);
        product.setIsActive(true);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(product.getCreatedAt());
        return product;
    }
}
