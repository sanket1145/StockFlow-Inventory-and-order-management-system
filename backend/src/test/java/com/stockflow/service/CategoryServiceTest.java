package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.stockflow.dto.CategoryRequestDTO;
import com.stockflow.dto.CategoryResponseDTO;
import com.stockflow.entity.Category;
import com.stockflow.exception.BusinessRuleViolationException;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CategoryRepository;
import com.stockflow.repository.ProductRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryRepository, productRepository);
    }

    @Test
    void createsCategoryAndReturnsDto() {
        CategoryRequestDTO request = new CategoryRequestDTO("Electronics", "Devices");
        Category saved = category(4L, "Electronics");
        saved.setDescription("Devices");
        when(categoryRepository.existsByCategoryName("Electronics")).thenReturn(false);
        when(categoryRepository.save(org.mockito.ArgumentMatchers.any(Category.class))).thenReturn(saved);

        CategoryResponseDTO response = categoryService.createCategory(request);

        assertEquals(4L, response.getCategoryId());
        assertEquals("Electronics", response.getCategoryName());
        assertEquals("Devices", response.getDescription());
    }

    @Test
    void rejectsDuplicateCategoryName() {
        when(categoryRepository.existsByCategoryName("Electronics")).thenReturn(true);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> categoryService.createCategory(new CategoryRequestDTO("Electronics", null)));
    }

    @Test
    void rejectsMissingCategory() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> categoryService.getCategoryById(99L));
    }

    @Test
    void preventsDeletingCategoryWithProducts() {
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(category(4L, "Electronics")));
        when(productRepository.existsByCategory_CategoryId(4L)).thenReturn(true);

        assertThrows(BusinessRuleViolationException.class, () -> categoryService.deleteCategory(4L));
    }

    @Test
    void allowsUpdatingCategoryWithoutChangingItsName() {
        Category existing = category(4L, "Electronics");
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByCategoryNameAndCategoryIdNot("Electronics", 4L)).thenReturn(false);
        when(categoryRepository.save(existing)).thenReturn(existing);

        CategoryResponseDTO response = categoryService.updateCategory(
                4L, new CategoryRequestDTO("Electronics", "Updated"));

        assertEquals("Electronics", response.getCategoryName());
        assertEquals("Updated", response.getDescription());
        assertEquals(existing.getCreatedAt(), response.getCreatedAt());
    }

    private Category category(Long id, String name) {
        Category category = new Category();
        category.setCategoryId(id);
        category.setCategoryName(name);
        category.setCreatedAt(LocalDateTime.now());
        return category;
    }
}
