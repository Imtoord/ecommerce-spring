package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.CouponRequest;
import com.tarek.ecommerce.dto.response.CouponResponse;
import com.tarek.ecommerce.service.CouponService;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.ResponseShaper;
import com.tarek.ecommerce.util.Responses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService couponService;
    private final ResponseShaper shaper;

    public CouponController(CouponService couponService, ResponseShaper shaper) {
        this.couponService = couponService;
        this.shaper = shaper;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        PageResult<CouponResponse> result = couponService.list(params);
        List<Object> data = shaper.shape(result.content(), new ApiFeatures(ApiFeatures.from(params)).fields());
        return ResponseEntity.ok(Responses.paged(data, result.pagination()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody CouponRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("Coupon create successfully", couponService.create(request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(couponService.get(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id,
                                                      @Valid @RequestBody CouponRequest request) {
        return ResponseEntity.ok(Responses.ok("Coupon  updated successfully", couponService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        couponService.delete(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
