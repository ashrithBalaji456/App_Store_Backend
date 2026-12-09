package com.ashrithlabs.appstore.application.service;

import com.ashrithlabs.appstore.application.dto.CategoryRequest;
import com.ashrithlabs.appstore.application.dto.CategoryResponse;
import com.ashrithlabs.appstore.application.entity.ApplicationCategory;
import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.mapper.ApplicationMapper;
import com.ashrithlabs.appstore.application.repository.ApplicationCategoryRepository;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.application.repository.ApplicationSpecifications;
import com.ashrithlabs.appstore.common.exception.BadRequestException;
import com.ashrithlabs.appstore.common.exception.DuplicateResourceException;
import com.ashrithlabs.appstore.common.exception.ResourceNotFoundException;
import com.ashrithlabs.appstore.common.validation.SlugUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CategoryService {

    private final ApplicationCategoryRepository categoryRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationMapper applicationMapper;

    public CategoryService(
            ApplicationCategoryRepository categoryRepository,
            ApplicationRepository applicationRepository,
            ApplicationMapper applicationMapper
    ) {
        this.categoryRepository = categoryRepository;
        this.applicationRepository = applicationRepository;
        this.applicationMapper = applicationMapper;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAllCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(cat -> {
                    long count = applicationRepository.count(
                            ApplicationSpecifications.filter(null, cat.getSlug(), null, null, ApplicationStatus.PUBLISHED, null));
                    return applicationMapper.toCategoryResponse(cat, count);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategory(UUID id) {
        ApplicationCategory category = findCategoryById(id);
        long count = applicationRepository.count(
                ApplicationSpecifications.filter(null, category.getSlug(), null, null, ApplicationStatus.PUBLISHED, null));
        return applicationMapper.toCategoryResponse(category, count);
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category with name '" + name + "' already exists");
        }
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new DuplicateResourceException("Category with slug '" + slug + "' already exists");
        }

        ApplicationCategory category = new ApplicationCategory();
        category.setName(name);
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setIconName(request.iconName());
        category.setDisplayOrder(request.displayOrder() != null ? request.displayOrder() : 0);

        ApplicationCategory saved = categoryRepository.save(category);
        return applicationMapper.toCategoryResponse(saved, 0L);
    }

    @Transactional
    public CategoryResponse updateCategory(UUID id, CategoryRequest request) {
        ApplicationCategory category = findCategoryById(id);
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Category with name '" + name + "' already exists");
        }
        if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new DuplicateResourceException("Category with slug '" + slug + "' already exists");
        }

        category.setName(name);
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setIconName(request.iconName());
        if (request.displayOrder() != null) {
            category.setDisplayOrder(request.displayOrder());
        }

        ApplicationCategory saved = categoryRepository.save(category);
        long count = applicationRepository.count(
                ApplicationSpecifications.filter(null, saved.getSlug(), null, null, ApplicationStatus.PUBLISHED, null));
        return applicationMapper.toCategoryResponse(saved, count);
    }

    @Transactional
    public void deleteCategory(UUID id) {
        ApplicationCategory category = findCategoryById(id);
        categoryRepository.delete(category);
    }

    public ApplicationCategory findCategoryById(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    private String resolveSlug(String requestedSlug, String name) {
        String slug = (requestedSlug != null && !requestedSlug.isBlank())
                ? requestedSlug.trim().toLowerCase()
                : SlugUtils.slugify(name);
        if (slug.isBlank()) {
            throw new BadRequestException("A valid category slug could not be generated");
        }
        return slug;
    }
}
