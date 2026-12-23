package com.tarek.ecommerce.repository;

import com.tarek.ecommerce.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long>, JpaSpecificationExecutor<Review> {

    Optional<Review> findByUserIdAndProductId(Long userId, Long productId);

    boolean existsByUserIdAndProductId(Long userId, Long productId);

    /** Same aggregate the Node Review.getAverageRating static runs after a save or delete. */
    @Query("select avg(r.rating) as average, count(r) as total from Review r where r.product.id = :productId")
    RatingSummary summarize(@Param("productId") Long productId);

    interface RatingSummary {
        Double getAverage();

        Long getTotal();
    }
}
