package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.BrandRequest;
import com.tarek.ecommerce.dto.response.BrandResponse;
import com.tarek.ecommerce.entity.Brand;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.BrandRepository;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import com.tarek.ecommerce.util.Slugs;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class BrandService {

    private final BrandRepository repository;

    public BrandService(BrandRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResult<BrandResponse> list(org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params));
        Page<Brand> page = repository.findAll(features.specification(), features.pageable());
        return new PageResult<>(page.getContent().stream().map(BrandResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    @Transactional(readOnly = true)
    public BrandResponse get(Long id) {
        return BrandResponse.from(find(id));
    }

    @Transactional
    public BrandResponse create(BrandRequest request, String imageUrl) {
        if (repository.existsByName(request.name())) {
            throw ApiException.badRequest("Brand is already exist");
        }
        Brand brand = new Brand();
        brand.setName(request.name());
        brand.setSlug(Slugs.slugify(request.name()));
        brand.setImage(imageUrl != null ? imageUrl : request.image());
        return BrandResponse.from(repository.save(brand));
    }

    @Transactional
    public BrandResponse update(Long id, BrandRequest request, String imageUrl) {
        Brand brand = find(id);
        if (request.name() != null && !request.name().isBlank() && !request.name().equals(brand.getName())) {
            if (repository.existsByName(request.name())) {
                throw ApiException.badRequest("Brand is already exist");
            }
            brand.setName(request.name());
            brand.setSlug(Slugs.slugify(request.name()));
        }
        if (imageUrl != null) {
            brand.setImage(imageUrl);
        } else if (request.image() != null) {
            brand.setImage(request.image());
        }
        return BrandResponse.from(repository.save(brand));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    public Brand find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Brand not found"));
    }
}
