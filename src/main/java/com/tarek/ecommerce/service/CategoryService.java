package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.CategoryRequest;
import com.tarek.ecommerce.dto.response.CategoryResponse;
import com.tarek.ecommerce.entity.Category;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.CategoryRepository;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import com.tarek.ecommerce.util.Slugs;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class CategoryService {

    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResult<CategoryResponse> list(org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params));
        Page<Category> page = repository.findAll(features.specification(), features.pageable());
        return new PageResult<>(page.getContent().stream().map(CategoryResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    @Transactional(readOnly = true)
    public CategoryResponse get(Long id) {
        return CategoryResponse.from(find(id));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request, String imageUrl) {
        if (repository.existsByName(request.name())) {
            throw ApiException.badRequest("Category is already exist");
        }
        Category category = new Category();
        category.setName(request.name());
        category.setSlug(Slugs.slugify(request.name()));
        category.setImage(imageUrl != null ? imageUrl : request.image());
        return CategoryResponse.from(repository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request, String imageUrl) {
        Category category = find(id);
        if (request.name() != null && !request.name().isBlank() && !request.name().equals(category.getName())) {
            if (repository.existsByName(request.name())) {
                throw ApiException.badRequest("Category is already exist");
            }
            category.setName(request.name());
            category.setSlug(Slugs.slugify(request.name()));
        }
        if (imageUrl != null) {
            category.setImage(imageUrl);
        } else if (request.image() != null) {
            category.setImage(request.image());
        }
        return CategoryResponse.from(repository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    public Category find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Category not found"));
    }
}
