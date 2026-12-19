package com.revibe.repository;

import com.revibe.entity.Order;
import com.revibe.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);

    List<Order> findBySellerIdOrderByCreatedAtDesc(Long sellerId);

    List<Order> findBySellerIdAndStatusInOrderByCreatedAtDesc(Long sellerId, Collection<OrderStatus> statuses);

    boolean existsByListingIdAndStatusIn(Long listingId, Collection<OrderStatus> statuses);

    long countBySellerIdAndStatusIn(Long sellerId, Collection<OrderStatus> statuses);

    long countByBuyerId(Long buyerId);

    long countByStatus(OrderStatus status);

    @Query("select sum(o.priceAtPurchase) from Order o where o.seller.id = :sellerId and o.status = :status")
    BigDecimal sumBySellerAndStatus(@Param("sellerId") Long sellerId, @Param("status") OrderStatus status);

    @Query("select sum(o.priceAtPurchase) from Order o where o.status = :status")
    BigDecimal sumByStatus(@Param("status") OrderStatus status);

    /** Rows of [year, month, count, revenue] for one seller (cancelled orders excluded by the caller). */
    @Query("""
            select year(o.createdAt), month(o.createdAt), count(o), sum(o.priceAtPurchase)
            from Order o
            where o.seller.id = :sellerId and o.status in :statuses and o.createdAt >= :from
            group by year(o.createdAt), month(o.createdAt)
            """)
    List<Object[]> monthlyForSeller(@Param("sellerId") Long sellerId,
                                    @Param("statuses") Collection<OrderStatus> statuses,
                                    @Param("from") LocalDateTime from);

    @Query("""
            select year(o.createdAt), month(o.createdAt), count(o), sum(o.priceAtPurchase)
            from Order o
            where o.status in :statuses and o.createdAt >= :from
            group by year(o.createdAt), month(o.createdAt)
            """)
    List<Object[]> monthlyAll(@Param("statuses") Collection<OrderStatus> statuses, @Param("from") LocalDateTime from);

    @Query("select o.status, count(o) from Order o group by o.status")
    List<Object[]> countGroupedByStatus();

    /** Rows of [listingId, number of orders] for the seller's listings (performance table). */
    @Query("select o.listing.id, count(o) from Order o where o.seller.id = :sellerId and o.status <> :excluded group by o.listing.id")
    List<Object[]> orderCountsByListing(@Param("sellerId") Long sellerId, @Param("excluded") OrderStatus excluded);

    @Query("select o from Order o")
    Page<Order> findAllPaged(Pageable pageable);
}
