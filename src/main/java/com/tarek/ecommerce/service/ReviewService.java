package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.ReviewRequest;
import com.tarek.ecommerce.dto.response.ReviewResponse;
import com.tarek.ecommerce.entity.Product;
import com.tarek.ecommerce.entity.Review;
import com.tarek.ecommerce.entity.Role;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.ProductRepository;
import com.tarek.ecommerce.repository.ReviewRepository;
import com.tarek.ecommerce.repository.UserRepository;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public ReviewService(ReviewRepository reviewRepository,
                         ProductRepository productRepository,
                         UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<ReviewResponse> listForProduct(Long productId, org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params));
        Specification<Review> specification = features.specification();
        if (productId != null) {
            specification = specification.and(
                    (root, query, cb) -> cb.equal(root.get("product").get("id"), productId));
        }
        Page<Review> page = reviewRepository.findAll(specification, features.pageable());
        return new PageResult<>(page.getContent().stream().map(ReviewResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    @Transactional(readOnly = true)
    public ReviewResponse get(Long id) {
        return ReviewResponse.from(find(id));
    }

    @Transactional
    public ReviewResponse create(Long userId, Long productId, ReviewRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product not found"));
        if (reviewRepository.existsByUserIdAndProductId(userId, productId)) {
            throw ApiException.badRequest("You already reviewed this product!!!!");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));

        Review review = new Review();
        review.setTitle(request.title());
        review.setRating(request.rating());
        review.setUser(user);
        review.setProduct(product);
        Review saved = reviewRepository.save(review);
        refreshProductRating(productId);
        return ReviewResponse.from(saved);
    }

    @Transactional
    public ReviewResponse update(Long id, Long userId, Role role, ReviewRequest request) {
        Review review = find(id);
        requireOwner(review, userId, role);
        if (request.title() != null) {
            review.setTitle(request.title());
        }
        if (request.rating() != null) {
            review.setRating(request.rating());
        }
        Review saved = reviewRepository.save(review);
        refreshProductRating(review.getProduct().getId());
        return ReviewResponse.from(saved);
    }

    @Transactional
    public void delete(Long id, Long userId, Role role) {
        Review review = find(id);
        requireOwner(review, userId, role);
        Long productId = review.getProduct().getId();
        reviewRepository.delete(review);
        refreshProductRating(productId);
    }

    /** Recomputes product.averageRating and product.reviewCount, like Review.getAverageRating in Node. */
    @Transactional
    public void refreshProductRating(Long productId) {
        ReviewRepository.RatingSummary summary = reviewRepository.summarize(productId);
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return;
        }
        if (summary == null || summary.getAverage() == null) {
            product.setAverageRating(null);
            product.setReviewCount(0);
        } else {
            product.setAverageRating(BigDecimal.valueOf(summary.getAverage()).setScale(2, RoundingMode.HALF_UP));
            product.setReviewCount(summary.getTotal() == null ? 0 : summary.getTotal().intValue());
        }
        productRepository.save(product);
    }

    private void requireOwner(Review review, Long userId, Role role) {
        if (role != Role.admin && !review.getUser().getId().equals(userId)) {
            throw ApiException.badRequest("You can't modify this review");
        }
    }

    public Review find(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Review not found"));
    }
}
