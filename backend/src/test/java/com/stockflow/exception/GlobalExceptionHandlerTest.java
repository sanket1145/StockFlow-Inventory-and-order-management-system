package com.stockflow.exception;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockflow.dto.ProductRequestDTO;
import jakarta.validation.Valid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestExceptionController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void handlesMethodArgumentNotValidWith400AndFieldErrors() throws Exception {
        String invalidProductJson = """
                {
                  "productCode": "",
                  "price": -10.00,
                  "stockQuantity": -1
                }
                """;

        mockMvc.perform(post("/test/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidProductJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.message").value("One or more request fields failed validation"))
                .andExpect(jsonPath("$.path").value("/test/products"))
                .andExpect(jsonPath("$.fieldErrors.productCode").exists())
                .andExpect(jsonPath("$.fieldErrors.productName").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.stockQuantity").exists())
                .andExpect(jsonPath("$.fieldErrors.categoryId").exists());
    }

    @Test
    void handlesResourceNotFoundWith404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Product not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/test/not-found"));
    }

    @Test
    void handlesBusinessRuleViolationWith409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Category name is already in use"));
    }

    @Test
    void handlesDatabaseConstraintConflictWithoutExposingDetails() throws Exception {
        mockMvc.perform(get("/test/data-conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("The request conflicts with existing data"))
                .andExpect(jsonPath("$.message", not(containsString("private-db-detail"))));
    }

    @Test
    void handlesMalformedJsonWith400() throws Exception {
        mockMvc.perform(post("/test/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/test/products"));
    }

    @Test
    void handlesUnexpectedExceptionWith500WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected internal server error occurred"))
                .andExpect(jsonPath("$.message", not(containsString("sensitive-db-detail"))))
                .andExpect(jsonPath("$.path").value("/test/unexpected"));
    }

    @RestController
    @RequestMapping("/test")
    static class TestExceptionController {

        @PostMapping("/products")
        public void createProduct(@Valid @RequestBody ProductRequestDTO request) {
        }

        @GetMapping("/not-found")
        public void notFound() {
            throw new ResourceNotFoundException("Product", "id", 999L);
        }

        @GetMapping("/conflict")
        public void conflict() {
            throw new BusinessRuleViolationException("Category name is already in use");
        }

        @GetMapping("/data-conflict")
        public void dataConflict() {
            throw new DataIntegrityViolationException("private-db-detail");
        }

        @GetMapping("/unexpected")
        public void unexpected() {
            throw new IllegalStateException("sensitive-db-detail");
        }
    }
}
