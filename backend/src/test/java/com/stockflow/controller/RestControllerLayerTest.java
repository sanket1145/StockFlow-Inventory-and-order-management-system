package com.stockflow.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockflow.dto.CategoryRequestDTO;
import com.stockflow.dto.CategoryResponseDTO;
import com.stockflow.dto.CustomerRequestDTO;
import com.stockflow.dto.CustomerResponseDTO;
import com.stockflow.dto.OrderRequestDTO;
import com.stockflow.dto.OrderResponseDTO;
import com.stockflow.dto.ProductRequestDTO;
import com.stockflow.dto.ProductResponseDTO;
import com.stockflow.dto.StockMovementResponseDTO;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.GlobalExceptionHandler;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.service.CategoryService;
import com.stockflow.service.CustomerService;
import com.stockflow.service.InventoryService;
import com.stockflow.service.OrderService;
import com.stockflow.service.ProductService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class RestControllerLayerTest {

    @Mock
    private CategoryService categoryService;

    @Mock
    private ProductService productService;

    @Mock
    private CustomerService customerService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private OrderService orderService;

    private MockMvc categoryMvc;
    private MockMvc productMvc;
    private MockMvc customerMvc;
    private MockMvc inventoryMvc;
    private MockMvc orderMvc;

    @BeforeEach
    void setUp() {
        Jwt jwt = Jwt.withTokenValue("controller-test-token")
                .header("alg", "none")
                .subject("operator")
                .claim("userId", 7L)
                .claim("role", "ADMIN")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();
        categoryMvc = standalone(new CategoryController(categoryService), exceptionHandler);
        productMvc = standalone(new ProductController(productService), exceptionHandler);
        customerMvc = standalone(new CustomerController(customerService), exceptionHandler);
        inventoryMvc = standalone(new InventoryController(inventoryService), exceptionHandler);
        orderMvc = standalone(new OrderController(orderService), exceptionHandler);
    }

    @Test
    void categoryEndpointsCreateAndRetrieveCategories() throws Exception {
        CategoryResponseDTO category = new CategoryResponseDTO(11L, "Office", "Office products", null);
        when(categoryService.createCategory(org.mockito.ArgumentMatchers.any(CategoryRequestDTO.class)))
                .thenReturn(category);
        when(categoryService.getAllCategories()).thenReturn(List.of(category));
        when(categoryService.getCategoryById(11L)).thenReturn(category);

        categoryMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryName\":\"Office\",\"description\":\"Office products\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/categories/11"))
                .andExpect(jsonPath("$.categoryId").value(11));
        categoryMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryName").value("Office"));
        categoryMvc.perform(get("/api/v1/categories/11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(11));
    }

    @Test
    void categoryNotFoundAndConflictUseGlobalExceptionHandler() throws Exception {
        when(categoryService.getCategoryById(404L))
                .thenThrow(new ResourceNotFoundException("Category", "id", 404L));
        when(categoryService.createCategory(org.mockito.ArgumentMatchers.any(CategoryRequestDTO.class)))
                .thenThrow(new BusinessRuleViolationException("Category name is already in use"));

        categoryMvc.perform(get("/api/v1/categories/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        categoryMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryName\":\"Office\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void productEndpointsCreateRetrieveAndSearchProducts() throws Exception {
        ProductResponseDTO product = product();
        when(productService.createProduct(
                org.mockito.ArgumentMatchers.any(ProductRequestDTO.class), eq(7L)))
                .thenReturn(product);
        when(productService.getProductById(21L)).thenReturn(product);
        when(productService.searchProducts("desk")).thenReturn(List.of(product));

        productMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/products/21"))
                .andExpect(jsonPath("$.productId").value(21));
        productMvc.perform(get("/api/v1/products/21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productCode").value("DESK-1"));
        productMvc.perform(get("/api/v1/products/search").param("keyword", "desk"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("Desk"));
        verify(productService).createProduct(
                org.mockito.ArgumentMatchers.any(ProductRequestDTO.class), eq(7L));
        verify(productService).searchProducts("desk");
    }

    @Test
    void invalidProductRequestReturnsBadRequestWithoutCallingService() throws Exception {
        productMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productCode\":\"\",\"productName\":\"\",\"price\":-1,"
                                + "\"stockQuantity\":-1,\"categoryId\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.productCode").exists());
    }

    @Test
    void customerEndpointsCreateRetrieveUpdateAndDeleteCustomers() throws Exception {
        CustomerResponseDTO customer = customer();
        when(customerService.createCustomer(
                org.mockito.ArgumentMatchers.any(CustomerRequestDTO.class))).thenReturn(customer);
        when(customerService.getCustomerById(31L)).thenReturn(customer);
        when(customerService.updateCustomer(
                eq(31L), org.mockito.ArgumentMatchers.any(CustomerRequestDTO.class))).thenReturn(customer);

        customerMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCustomerJson()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/customers/31"));
        customerMvc.perform(get("/api/v1/customers/31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("A. Customer"));
        customerMvc.perform(put("/api/v1/customers/31")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCustomerJson()))
                .andExpect(status().isOk());
        customerMvc.perform(delete("/api/v1/customers/31"))
                .andExpect(status().isNoContent());
        verify(customerService).deleteCustomer(31L);
    }

    @Test
    void inventoryEndpointsReadStockAndRecordMovements() throws Exception {
        StockMovementResponseDTO movement = movement();
        when(inventoryService.getCurrentStock(41L)).thenReturn(12);
        when(inventoryService.getStockMovementHistory(41L)).thenReturn(List.of(movement));
        when(inventoryService.addStock(41L, 3, 7L, "received")).thenReturn(movement);
        when(inventoryService.removeStock(41L, 2, 7L, "sale")).thenReturn(movement);
        when(inventoryService.adjustStock(41L, 10, 7L, "count")).thenReturn(Optional.of(movement));

        inventoryMvc.perform(get("/api/v1/inventory/products/41"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(12));
        inventoryMvc.perform(get("/api/v1/inventory/products/41/movements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(41));
        inventoryMvc.perform(post("/api/v1/inventory/stock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(movementRequestJson(3, "received")))
                .andExpect(status().isCreated());
        inventoryMvc.perform(post("/api/v1/inventory/stock-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(movementRequestJson(2, "sale")))
                .andExpect(status().isCreated());
        inventoryMvc.perform(post("/api/v1/inventory/adjustment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":41,\"newStockQuantity\":10,"
                                + "\"remarks\":\"count\"}"))
                .andExpect(status().isCreated());
        verify(inventoryService).addStock(41L, 3, 7L, "received");
        verify(inventoryService).removeStock(41L, 2, 7L, "sale");
        verify(inventoryService).adjustStock(41L, 10, 7L, "count");
    }

    @Test
    void unchangedInventoryAdjustmentReturnsNoContent() throws Exception {
        when(inventoryService.adjustStock(41L, 0, 7L, "count")).thenReturn(Optional.empty());

        inventoryMvc.perform(post("/api/v1/inventory/adjustment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":41,\"newStockQuantity\":0,"
                                + "\"remarks\":\"count\"}"))
                .andExpect(status().isNoContent());
        verify(inventoryService).adjustStock(41L, 0, 7L, "count");
    }

    @Test
    void orderEndpointsCreateRetrieveByCustomerAndCancelOrders() throws Exception {
        OrderResponseDTO order = order();
        when(orderService.createOrder(org.mockito.ArgumentMatchers.any(OrderRequestDTO.class)))
                .thenReturn(order);
        when(orderService.getAllOrders()).thenReturn(List.of(order));
        when(orderService.getOrderById(51L)).thenReturn(order);
        when(orderService.getOrdersByCustomer(31L)).thenReturn(List.of(order));
        when(orderService.getOrdersByStatus("CONFIRMED")).thenReturn(List.of(order));
        when(orderService.cancelOrder(51L, 7L)).thenReturn(order);

        orderMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validOrderJson()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/orders/51"));
        orderMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(51));
        orderMvc.perform(get("/api/v1/orders").param("status", "CONFIRMED"))
                .andExpect(status().isOk());
        orderMvc.perform(get("/api/v1/orders/51"))
                .andExpect(status().isOk());
        orderMvc.perform(get("/api/v1/orders/customer/31"))
                .andExpect(status().isOk());
        orderMvc.perform(put("/api/v1/orders/51/cancel"))
                .andExpect(status().isOk());
        verify(orderService).cancelOrder(51L, 7L);
    }

    private MockMvc standalone(Object controller, GlobalExceptionHandler exceptionHandler) {
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(exceptionHandler)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private ProductResponseDTO product() {
        ProductResponseDTO response = new ProductResponseDTO();
        response.setProductId(21L);
        response.setProductCode("DESK-1");
        response.setProductName("Desk");
        response.setPrice(new BigDecimal("25.00"));
        response.setStockQuantity(0);
        response.setCategoryId(11L);
        return response;
    }

    private CustomerResponseDTO customer() {
        CustomerResponseDTO response = new CustomerResponseDTO();
        response.setCustomerId(31L);
        response.setCustomerName("A. Customer");
        response.setEmail("customer@example.com");
        return response;
    }

    private StockMovementResponseDTO movement() {
        StockMovementResponseDTO response = new StockMovementResponseDTO();
        response.setMovementId(61L);
        response.setProductId(41L);
        response.setMovementType("IN");
        response.setQuantity(3);
        return response;
    }

    private OrderResponseDTO order() {
        OrderResponseDTO response = new OrderResponseDTO();
        response.setOrderId(51L);
        response.setStatus("CONFIRMED");
        return response;
    }

    private String validProductJson() {
        return "{\"productCode\":\"DESK-1\",\"productName\":\"Desk\",\"price\":25.00,"
                + "\"stockQuantity\":0,\"categoryId\":11}";
    }

    private String validCustomerJson() {
        return "{\"customerName\":\"A. Customer\",\"email\":\"customer@example.com\"}";
    }

    private String movementRequestJson(int quantity, String remarks) {
        return "{\"productId\":41,\"quantity\":" + quantity
                + ",\"remarks\":\"" + remarks + "\"}";
    }

    private String validOrderJson() {
        return "{\"customerId\":31,\"items\":[{\"productId\":21,"
                + "\"quantity\":2}]}";
    }
}
