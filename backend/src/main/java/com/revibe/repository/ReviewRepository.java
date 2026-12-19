package com.revibe.repository;

import com.revibe.entity.Review;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByOrderId(Long orderId);

    List<Review> findByRatingGreaterThanEqualOrderByCreatedAtDesc(int rating, Pageable pageable);

    Page<Review> findBySellerIdOrderByCreatedAtDesc(Long sellerId, Pageable pageable);

    List<Review> findByReviewerIdOrderByCreatedAtDesc(Long reviewerId);

    long countByReviewerId(Long reviewerId);

    long countBySellerId(Long sellerId);

    @Query("select avg(r.rating) from Review r where r.seller.id = :sellerId")
    Double averageRating(@Param("sellerId") Long sellerId);

    /** Rows of [sellerId, average rating, review count] for many sellers at once (avoids N+1 queries). */
    @Query("select r.seller.id, avg(r.rating), count(r) from Review r where r.seller.id in :ids group by r.seller.id")
    List<Object[]> statsForSellers(@Param("ids") Collection<Long> ids);

    @Query("select r.order.id from Review r where r.order.id in :orderIds")
    List<Long> reviewedOrderIds(@Param("orderIds") Collection<Long> orderIds);

    @Query("select r from Review r")
    Page<Review> findAllPaged(Pageable pageable);
}
