package com.stockflow.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockflow.backend.controller.HealthController;
import com.stockflow.controller.AuthController;
import com.stockflow.controller.CategoryController;
import com.stockflow.controller.CustomerController;
import com.stockflow.controller.InventoryController;
import com.stockflow.controller.OrderController;
import com.stockflow.controller.ProductController;
import com.stockflow.dto.CategoryRequestDTO;
import com.stockflow.dto.CategoryResponseDTO;
import com.stockflow.dto.CustomerRequestDTO;
import com.stockflow.dto.CustomerResponseDTO;
import com.stockflow.dto.LoginRequestDTO;
import com.stockflow.dto.LoginResponseDTO;
import com.stockflow.dto.OrderRequestDTO;
import com.stockflow.dto.OrderResponseDTO;
import com.stockflow.dto.ProductRequestDTO;
import com.stockflow.dto.ProductResponseDTO;
import com.stockflow.dto.RegisterRequestDTO;
import com.stockflow.dto.StockMovementResponseDTO;
import com.stockflow.exception.GlobalExceptionHandler;
import com.stockflow.repository.UserRepository;
import com.stockflow.service.AuthService;
import com.stockflow.service.CategoryService;
import com.stockflow.service.CustomerService;
import com.stockflow.service.InventoryService;
import com.stockflow.service.OrderService;
import com.stockflow.service.ProductService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        AuthController.class,
        HealthController.class,
        CategoryController.class,
        ProductController.class,
        CustomerController.class,
        InventoryController.class,
        OrderController.class
}, properties = {
        "stockflow.security.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "stockflow.security.jwt.expiration-seconds=900"
})
@Import({
        SecurityConfiguration.class,
        StockflowUserDetailsService.class,
        JwtTokenService.class,
        GlobalExceptionHandler.class
})
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private InventoryService inventoryService;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void healthAndLoginArePublic() throws Exception {
        LoginResponseDTO loginResponse = loginResponse("ADMIN", "login.jwt.token");
        when(authService.login(any(LoginRequestDTO.class))).thenReturn(loginResponse);
        when(authService.register(any(RegisterRequestDTO.class)))
                .thenReturn(loginResponse("STAFF", "register.jwt.token"));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin@example.com\",\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("login.jwt.token"))
                .andExpect(jsonPath("$.roleName").value("ADMIN"));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"new-staff\",\"email\":\"staff@example.com\","
                                + "\"password\":\"long-enough-password\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roleName").value("STAFF"));
    }

    @Test
    void configuredPasswordEncoderHashesPasswordsWithBcrypt() {
        String encoded = passwordEncoder.encode("strong-test-password");

        org.junit.jupiter.api.Assertions.assertTrue(encoded.startsWith("$2"));
        org.junit.jupiter.api.Assertions.assertTrue(
                passwordEncoder.matches("strong-test-password", encoded));
    }

    @Test
    void invalidLoginReturnsGenericUnauthorizedResponse() throws Exception {
        when(authService.login(any(LoginRequestDTO.class)))
                .thenThrow(new org.springframework.security.authentication.BadCredentialsException(
                        "credential detail must not be exposed"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"unknown\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username/email or password"));
    }

    @Test
    void missingInvalidAndExpiredBearerTokensReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/products").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/products")
                        .header("Authorization", "Bearer " + token("STAFF", 7L, Instant.now().minusSeconds(120))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void signedJwtGrantsAccessToPermittedProductReads() throws Exception {
        when(productService.getAllProducts()).thenReturn(List.of(product()));

        mockMvc.perform(get("/api/v1/products")
                        .header("Authorization", "Bearer " + token("STAFF", 7L, Instant.now().plusSeconds(120))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(21));
    }

    @Test
    void adminCanManageCategoriesAndCreateProductAsAuthenticatedUser() throws Exception {
        when(categoryService.createCategory(any(CategoryRequestDTO.class)))
                .thenReturn(new CategoryResponseDTO(11L, "Office", null, null));
        when(productService.createProduct(any(ProductRequestDTO.class), eq(7L))).thenReturn(product());

        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + token("ADMIN", 7L, Instant.now().plusSeconds(120)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryName\":\"Office\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + token("ADMIN", 7L, Instant.now().plusSeconds(120)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson()))
                .andExpect(status().isCreated());
        verify(productService).createProduct(any(ProductRequestDTO.class), eq(7L));
    }

    @Test
    void staffCanOperateCustomersAndOrdersButCannotUseAdminOnlyRoutes() throws Exception {
        when(customerService.createCustomer(any(CustomerRequestDTO.class))).thenReturn(customer());
        when(orderService.createOrder(any(OrderRequestDTO.class))).thenReturn(order());
        when(orderService.cancelOrder(51L, 7L)).thenReturn(order());
        when(productService.getAllProducts()).thenReturn(List.of(product()));

        String staffToken = token("STAFF", 7L, Instant.now().plusSeconds(120));
        mockMvc.perform(get("/api/v1/products").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"A. Customer\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":31,\"createdByUserId\":999,"
                                + "\"items\":[{\"productId\":21,\"quantity\":1}]}"))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/v1/orders/51/cancel")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());

        org.mockito.ArgumentCaptor<OrderRequestDTO> orderCaptor =
                org.mockito.ArgumentCaptor.forClass(OrderRequestDTO.class);
        verify(orderService).createOrder(orderCaptor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(7L, orderCaptor.getValue().getCreatedByUserId());
        verify(orderService).cancelOrder(51L, 7L);

        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryName\":\"Forbidden\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/inventory/stock-in")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":21,\"quantity\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminInventoryMutationUsesJwtUserIdAndCorsIsLimitedToReactOrigin() throws Exception {
        StockMovementResponseDTO movement = new StockMovementResponseDTO();
        movement.setMovementId(81L);
        movement.setProductId(21L);
        when(inventoryService.addStock(21L, 5, 7L, "restock")).thenReturn(movement);

        mockMvc.perform(post("/api/v1/inventory/stock-in")
                        .header("Authorization", "Bearer " + token("ADMIN", 7L, Instant.now().plusSeconds(120)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":21,\"quantity\":5,\"remarks\":\"restock\"}"))
                .andExpect(status().isCreated());
        verify(inventoryService).addStock(21L, 5, 7L, "restock");

        mockMvc.perform(options("/api/v1/products")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
        mockMvc.perform(options("/api/v1/products")
                        .header("Origin", "https://untrusted.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    private String token(String role, Long userId, Instant expiresAt) {
        Instant issuedAt = expiresAt.isBefore(Instant.now())
                ? expiresAt.minusSeconds(30)
                : Instant.now().minusSeconds(1);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(SecurityConfiguration.JWT_ISSUER)
                .subject("user-" + userId)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("userId", userId)
                .claim("role", role)
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private LoginResponseDTO loginResponse(String role, String token) {
        LoginResponseDTO response = new LoginResponseDTO();
        response.setUserId(7L);
        response.setUsername("test-user");
        response.setEmail("test@example.com");
        response.setRoleName(role);
        response.setAccessToken(token);
        response.setTokenType("Bearer");
        response.setExpiresInSeconds(900L);
        return response;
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
                + "\"stockQuantity\":3,\"categoryId\":11}";
    }
}
