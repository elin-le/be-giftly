package elin.le.giftly.review.repository;

import elin.le.giftly.review.dto.ProductReviewSummary;
import elin.le.giftly.review.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Page<Review> findByProductId(UUID productId, Pageable pageable);
    Page<Review> findByUserId(UUID userId, Pageable pageable);
    Page<Review> findByProductIdAndUserId(UUID productId, UUID userId, Pageable pageable);
    
    @Query("SELECT COALESCE(AVG(r.rating), 0.0) FROM Review r WHERE r.product.id = :productId")
    double findAverageRatingByProductId(@Param("productId") UUID productId);
    
    @Query("SELECT COUNT(r) FROM Review r WHERE r.product.id = :productId")
    long countByProductId(@Param("productId") UUID productId);

    @Query("SELECT new elin.le.giftly.review.dto.ProductReviewSummary(r.product.id, COALESCE(AVG(r.rating), 0.0), COUNT(r)) " +
            "FROM Review r WHERE r.product.id IN :productIds GROUP BY r.product.id")
    List<ProductReviewSummary> summarizeByProductIds(@Param("productIds") Collection<UUID> productIds);

    @Query("SELECT r FROM Review r WHERE r.product.id = :productId ORDER BY r.rating DESC")
    Page<Review> findByProductIdOrderByRatingDesc(@Param("productId") UUID productId, Pageable pageable);

    @Query("SELECT r FROM Review r WHERE r.userId = :userId ORDER BY r.createdAt DESC")
    Page<Review> findByUserIdOrderByCreatedAtDesc(@Param("userId") UUID userId, Pageable pageable);

    Page<Review> findByProductIdAndRating(UUID productId, Short rating, Pageable pageable);
}
