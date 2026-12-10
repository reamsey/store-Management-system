package com.storesaas.productservice.category.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.category.api.CategoryDtos.CategoryResponse;
import com.storesaas.productservice.category.api.CategoryDtos.CategoryTreeResponse;
import com.storesaas.productservice.category.api.CategoryDtos.CreateCategoryRequest;
import com.storesaas.productservice.category.api.CategoryDtos.UpdateCategoryRequest;
import com.storesaas.productservice.category.domain.Category;
import com.storesaas.productservice.category.domain.CategoryRepository;
import com.storesaas.productservice.product.application.PaginationSupport;
import com.storesaas.productservice.product.domain.ProductErrorCode;
import com.storesaas.productservice.product.domain.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CategoryMapper categoryMapper;

    public CategoryService(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            CategoryMapper categoryMapper) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.categoryMapper = categoryMapper;
    }

    @Transactional
    public CategoryResponse create(CreateCategoryRequest request) {
        String slug = resolveSlug(request.slug(), request.name());
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new BusinessException(ProductErrorCode.CATEGORY_SLUG_EXISTS,
                    "Category slug already exists: " + slug);
        }
        validateParent(null, request.parentId());

        Category category = new Category();
        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setParentId(request.parentId());
        category.setActive(request.active() == null || request.active());

        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public CategoryResponse getById(UUID id) {
        return categoryMapper.toResponse(findCategory(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> list(PageRequestParams params) {
        Page<Category> page = categoryRepository.findAll(PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, categoryMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<CategoryTreeResponse> getTree() {
        List<Category> all = categoryRepository.findAllByOrderByNameAsc();
        Map<UUID, List<Category>> byParent = new LinkedHashMap<>();
        List<Category> roots = new ArrayList<>();

        for (Category c : all) {
            if (c.getParentId() == null) {
                roots.add(c);
            } else {
                byParent.computeIfAbsent(c.getParentId(), ignored -> new ArrayList<>()).add(c);
            }
        }
        return roots.stream()
                .map(root -> buildNode(root, byParent))
                .toList();
    }

    @Transactional
    public CategoryResponse update(UUID id, UpdateCategoryRequest request) {
        Category category = findCategory(id);
        String slug = resolveSlug(request.slug(), request.name());
        if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new BusinessException(ProductErrorCode.CATEGORY_SLUG_EXISTS,
                    "Category slug already exists: " + slug);
        }
        validateParent(id, request.parentId());

        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setParentId(request.parentId());
        if (request.active() != null) {
            category.setActive(request.active());
        }

        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Transactional
    public void delete(UUID id) {
        Category category = findCategory(id);
        if (categoryRepository.existsByParentId(id)) {
            throw new BusinessException(ProductErrorCode.CATEGORY_HAS_CHILDREN,
                    "Cannot delete category with child categories");
        }
        if (productRepository.existsByCategoryId(id)) {
            throw new BusinessException(ProductErrorCode.CATEGORY_IN_USE,
                    "Cannot delete category referenced by products");
        }
        categoryRepository.delete(category);
    }

    private Category findCategory(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.CATEGORY_NOT_FOUND));
    }

    private void validateParent(UUID currentId, UUID parentId) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(currentId)) {
            throw new BusinessException(ProductErrorCode.CATEGORY_CYCLE_DETECTED,
                    "Category cannot be its own parent");
        }
        Category cursor = findCategory(parentId);
        while (currentId != null && cursor.getParentId() != null) {
            if (cursor.getParentId().equals(currentId)) {
                throw new BusinessException(ProductErrorCode.CATEGORY_CYCLE_DETECTED,
                        "Category parent assignment creates a cycle");
            }
            cursor = findCategory(cursor.getParentId());
        }
    }

    private CategoryTreeResponse buildNode(Category category, Map<UUID, List<Category>> byParent) {
        List<CategoryTreeResponse> children = byParent.getOrDefault(category.getId(), List.of()).stream()
                .map(child -> buildNode(child, byParent))
                .toList();
        return new CategoryTreeResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.getParentId(),
                category.isActive(),
                children);
    }

    static String resolveSlug(String requestedSlug, String name) {
        String raw = (requestedSlug != null && !requestedSlug.isBlank()) ? requestedSlug : name;
        String normalized = raw.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return normalized.isBlank() ? "category-" + UUID.randomUUID().toString().substring(0, 8) : normalized;
    }
}
