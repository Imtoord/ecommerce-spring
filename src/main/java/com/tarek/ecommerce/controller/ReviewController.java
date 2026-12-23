package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.ReviewRequest;
import com.tarek.ecommerce.dto.response.ReviewResponse;
import com.tarek.ecommerce.security.AuthUser;
import com.tarek.ecommerce.service.ReviewService;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.ResponseShaper;
import com.tarek.ecommerce.util.Responses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class ReviewController {

    private final ReviewService reviewService;
    private final ResponseShaper shaper;

    public ReviewController(ReviewService reviewService, ResponseShaper shaper) {
        this.reviewService = reviewService;
        this.shaper = shaper;
    }

    @GetMapping("/api/products/{productId}/reviews")
    public ResponseEntity<Map<String, Object>> listForProduct(@PathVariable Long productId,
                                                              @RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        PageResult<ReviewResponse> result = reviewService.listForProduct(productId, params);
        List<Object> data = shaper.shape(result.content(), new ApiFeatures(ApiFeatures.from(params)).fields());
        return ResponseEntity.ok(Responses.paged(data, result.pagination()));
    }

    @PostMapping("/api/products/{productId}/reviews")
    public ResponseEntity<Map<String, Object>> create(@AuthenticationPrincipal AuthUser principal,
                                                      @PathVariable Long productId,
                                                      @Valid @RequestBody ReviewRequest request) {
        ReviewResponse review = reviewService.create(principal.id(), productId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("Review create successfully", review));
    }

    @GetMapping("/api/reviews/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(reviewService.get(id)));
    }

    @PutMapping("/api/reviews/{id}")
    public ResponseEntity<Map<String, Object>> update(@AuthenticationPrincipal AuthUser principal,
                                                      @PathVariable Long id,
                                                      @Valid @RequestBody ReviewRequest request) {
        ReviewResponse review = reviewService.update(id, principal.id(), principal.role(), request);
        return ResponseEntity.ok(Responses.ok("Review  updated successfully", review));
    }

    @DeleteMapping("/api/reviews/{id}")
    public ResponseEntity<Map<String, Object>> delete(@AuthenticationPrincipal AuthUser principal,
                                                      @PathVariable Long id) {
        reviewService.delete(id, principal.id(), principal.role());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
