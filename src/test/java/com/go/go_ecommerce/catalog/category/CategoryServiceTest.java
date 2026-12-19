package com.go.go_ecommerce.catalog.category;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.go.go_ecommerce.catalog.category.dto.CategoryRequest;
import com.go.go_ecommerce.catalog.entity.Category;
import com.go.go_ecommerce.catalog.repository.CategoryRepository;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import com.go.go_ecommerce.shared.exception.ConflictException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Spy
    private CategoryMapper categoryMapper = Mappers.getMapper(CategoryMapper.class);

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void createCategoryRejectsDuplicateSlugWithConflict() {
        when(categoryRepository.existsBySlug("apparel")).thenReturn(true);

        CategoryRequest request = new CategoryRequest("apparel", "Apparel", null, null, null, 0, true);

        assertThatThrownBy(() -> categoryService.createCategory(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("apparel");
    }

    @Test
    void updateCategoryRejectsSelfParenting() {
        Category existing = Category.builder().slug("tops").name("Tops").build();
        ReflectionTestUtils.setField(existing, "id", 10L);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsBySlugAndIdNot("tops", 10L)).thenReturn(false);

        CategoryRequest request = new CategoryRequest("tops", "Tops", null, null, 10L, 0, true);

        assertThatThrownBy(() -> categoryService.updateCategory(10L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("own parent");
    }

    @Test
    void updateCategoryRejectsCyclicHierarchy() {
        Category root = Category.builder().slug("root").name("Root").build();
        ReflectionTestUtils.setField(root, "id", 1L);
        Category child = Category.builder().slug("child").name("Child").parent(root).build();
        ReflectionTestUtils.setField(child, "id", 2L);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(root));
        when(categoryRepository.existsBySlugAndIdNot("root", 1L)).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(child));
        when(categoryRepository.wouldCreateCycle(2L, 1L)).thenReturn(true);

        CategoryRequest request = new CategoryRequest("root", "Root", null, null, 2L, 0, true);

        assertThatThrownBy(() -> categoryService.updateCategory(1L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("cyclic");
    }

    @Test
    void deleteCategoryRejectsWhenChildrenExist() {
        Category parent = Category.builder().slug("parent").name("Parent").build();
        ReflectionTestUtils.setField(parent, "id", 5L);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(parent));
        when(categoryRepository.existsByParentId(5L)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.deleteCategory(5L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("child");
        verify(categoryRepository, never()).delete(parent);
    }
}
