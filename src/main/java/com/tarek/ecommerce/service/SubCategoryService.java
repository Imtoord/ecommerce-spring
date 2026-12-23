package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.SubCategoryRequest;
import com.tarek.ecommerce.dto.response.SubCategoryResponse;
import com.tarek.ecommerce.entity.Category;
import com.tarek.ecommerce.entity.SubCategory;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.CategoryRepository;
import com.tarek.ecommerce.repository.SubCategoryRepository;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import com.tarek.ecommerce.util.Slugs;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class SubCategoryService {

    private final SubCategoryRepository repository;
    private final CategoryRepository categoryRepository;

    public SubCategoryService(SubCategoryRepository repository, CategoryRepository categoryRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
    }

    /** @param categoryId when present (nested route), only that category's subcategories are listed */
    @Transactional(readOnly = true)
    public PageResult<SubCategoryResponse> list(Long categoryId, org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params));
        Specification<SubCategory> specification = features.specification();
        if (categoryId != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        }
        Page<SubCategory> page = repository.findAll(specification, features.pageable());
        return new PageResult<>(page.getContent().stream().map(SubCategoryResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    @Transactional(readOnly = true)
    public SubCategoryResponse get(Long id) {
        return SubCategoryResponse.from(find(id));
    }

    @Transactional
    public SubCategoryResponse create(Long categoryId, SubCategoryRequest request) {
        Long targetCategory = categoryId != null ? categoryId : request.categoryId();
        Category category = categoryRepository.findById(targetCategory)
                .orElseThrow(() -> ApiException.notFound("category not found"));
        if (repository.existsByName(request.name())) {
            throw ApiException.badRequest("SubCategory is already exist");
        }
        SubCategory subCategory = new SubCategory();
        subCategory.setName(request.name());
        subCategory.setSlug(Slugs.slugify(request.name()));
        subCategory.setCategory(category);
        return SubCategoryResponse.from(repository.save(subCategory));
    }

    @Transactional
    public SubCategoryResponse update(Long id, SubCategoryRequest request) {
        SubCategory subCategory = find(id);
        if (request.name() != null && !request.name().isBlank() && !request.name().equals(subCategory.getName())) {
            if (repository.existsByName(request.name())) {
                throw ApiException.badRequest("SubCategory is already exist");
            }
            subCategory.setName(request.name());
            subCategory.setSlug(Slugs.slugify(request.name()));
        }
        if (request.categoryId() != null && !request.categoryId().equals(subCategory.getCategory().getId())) {
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> ApiException.notFound("category not found"));
            subCategory.setCategory(category);
        }
        return SubCategoryResponse.from(repository.save(subCategory));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    public SubCategory find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("SubCategory not found"));
    }
}
