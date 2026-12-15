package com.go.go_ecommerce.catalog.category;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import com.go.go_ecommerce.catalog.category.dto.CategoryRequest;
import com.go.go_ecommerce.catalog.category.dto.CategoryResponse;
import com.go.go_ecommerce.catalog.category.dto.PublicCategoryDetailResponse;
import com.go.go_ecommerce.catalog.category.dto.PublicCategoryResponse;
import com.go.go_ecommerce.catalog.entity.Category;
import com.go.go_ecommerce.catalog.repository.CategoryRepository;
import com.go.go_ecommerce.shared.dto.PageResponse;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import com.go.go_ecommerce.shared.exception.ConflictException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private static final Set<String> SORTABLE = Set.of("id", "name", "slug", "position", "createdAt");

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> listCategories(Pageable pageable) {
        Pageable validated = CatalogConstraints.validatePageable(pageable, SORTABLE);
        return PageResponse.from(categoryRepository.findAll(validated).map(CategoryResponse::from));
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategory(Long id) {
        return CategoryResponse.from(findCategory(id));
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String slug = request.slug().trim();
        if (categoryRepository.existsBySlug(slug)) {
            throw new ConflictException("Category slug already exists: " + slug);
        }
        Category parent = request.parentId() != null ? resolveParent(request.parentId()) : null;

        Category category = Category.builder()
                .parent(parent)
                .slug(slug)
                .name(request.name().trim())
                .nameAr(CatalogConstraints.trimToNull(request.nameAr()))
                .description(CatalogConstraints.trimToNull(request.description()))
                .position(request.position())
                .active(request.isActive())
                .build();
        return CategoryResponse.from(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = findCategory(id);
        String slug = request.slug().trim();
        if (categoryRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ConflictException("Category slug already exists: " + slug);
        }

        Category parent = null;
        if (request.parentId() != null) {
            if (request.parentId().equals(id)) {
                throw new BusinessRuleException("A category cannot be its own parent");
            }
            parent = resolveParent(request.parentId());
            if (categoryRepository.wouldCreateCycle(parent.getId(), id)) {
                throw new BusinessRuleException("Assigning this parent would create a cyclic category hierarchy");
            }
        }

        category.setParent(parent);
        category.setSlug(slug);
        category.setName(request.name().trim());
        category.setNameAr(CatalogConstraints.trimToNull(request.nameAr()));
        category.setDescription(CatalogConstraints.trimToNull(request.description()));
        category.setPosition(request.position() != null ? request.position() : 0);
        category.setActive(request.isActive());
        return CategoryResponse.from(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = findCategory(id);
        if (categoryRepository.existsByParentId(id)) {
            throw new ConflictException("Category has child categories; move or delete them first");
        }
        categoryRepository.delete(category);
        categoryRepository.flush();
    }

    @Transactional(readOnly = true)
    public List<PublicCategoryResponse> listVisibleCategories() {
        return categoryRepository.findVisibleTree().stream()
                .map(PublicCategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicCategoryDetailResponse getVisibleCategory(String slug) {
        Category category = categoryRepository
                .findBySlug(slug)
                .filter(Category::isActive)
                .filter(c -> !categoryRepository.findVisibleSubtreeIds(c.getId()).isEmpty())
                .orElseThrow(() -> new ResourceNotFoundException("Category", slug));
        List<PublicCategoryResponse> children =
                categoryRepository.findAllByParentIdAndActiveTrueOrderByPositionAscIdAsc(category.getId()).stream()
                        .map(PublicCategoryResponse::from)
                        .toList();
        return new PublicCategoryDetailResponse(PublicCategoryResponse.from(category), children);
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private Category resolveParent(Long parentId) {
        return categoryRepository
                .findById(parentId)
                .orElseThrow(() -> new BusinessRuleException("Parent category does not exist: " + parentId));
    }
}
