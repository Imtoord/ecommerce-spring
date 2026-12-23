package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.CouponRequest;
import com.tarek.ecommerce.dto.response.CouponResponse;
import com.tarek.ecommerce.entity.Coupon;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.CouponRepository;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class CouponService {

    private final CouponRepository repository;

    public CouponService(CouponRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResult<CouponResponse> list(org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params), "id");
        Page<Coupon> page = repository.findAll(features.specification(), features.pageable());
        return new PageResult<>(page.getContent().stream().map(CouponResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    @Transactional(readOnly = true)
    public CouponResponse get(Long id) {
        return CouponResponse.from(find(id));
    }

    @Transactional
    public CouponResponse create(CouponRequest request) {
        if (repository.existsByName(request.name())) {
            throw ApiException.badRequest("coupon name already exists");
        }
        Coupon coupon = new Coupon();
        coupon.setName(request.name());
        coupon.setExpired(request.expired());
        coupon.setDiscount(request.discount());
        return CouponResponse.from(repository.save(coupon));
    }

    @Transactional
    public CouponResponse update(Long id, CouponRequest request) {
        Coupon coupon = find(id);
        if (request.name() != null && !request.name().isBlank() && !request.name().equals(coupon.getName())) {
            if (repository.existsByName(request.name())) {
                throw ApiException.badRequest("coupon name already exists");
            }
            coupon.setName(request.name());
        }
        if (request.expired() != null) {
            coupon.setExpired(request.expired());
        }
        if (request.discount() != null) {
            coupon.setDiscount(request.discount());
        }
        return CouponResponse.from(repository.save(coupon));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    /** Used when a coupon is applied to a cart: it must exist and not be expired. */
    @Transactional(readOnly = true)
    public Coupon findUsable(String name) {
        Coupon coupon = findByNameOrNull(name);
        if (coupon == null) {
            throw ApiException.notFound("coupon not found");
        }
        if (coupon.getExpired().isBefore(Instant.now())) {
            throw ApiException.badRequest("coupon is expired");
        }
        return coupon;
    }

    @Transactional(readOnly = true)
    public Coupon findByNameOrNull(String name) {
        return repository.findByName(name).orElse(null);
    }

    public Coupon find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("coupon not found"));
    }
}
