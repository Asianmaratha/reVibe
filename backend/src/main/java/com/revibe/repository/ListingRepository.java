package com.revibe.repository;

import com.revibe.entity.Listing;
import com.revibe.enums.ItemCondition;
import com.revibe.enums.ListingStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ListingRepository extends JpaRepository<Listing, Long>, JpaSpecificationExecutor<Listing> {

    /** SELECT ... FOR UPDATE. Used while buying so that two buyers cannot take the same listing. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Listing l where l.id = :id")
    Optional<Listing> findByIdForUpdate(@Param("id") Long id);

    List<Listing> findBySellerIdAndStatusNotOrderByCreatedAtDesc(Long sellerId, ListingStatus status);

    List<Listing> findByStatusOrderByViewCountDesc(ListingStatus status, Pageable pageable);

    List<Listing> findByStatusOrderByCreatedAtDesc(ListingStatus status, Pageable pageable);

    /** Biggest discount first. */
    @Query("""
            select l from Listing l
            where l.status = :status and l.originalPrice is not null and l.originalPrice > l.price
            order by (l.originalPrice - l.price) / l.originalPrice desc
            """)
    List<Listing> findBestDeals(@Param("status") ListingStatus status, Pageable pageable);

    List<Listing> findByCategoryIdAndStatusAndIdNot(Long categoryId, ListingStatus status, Long id, Pageable pageable);

    long countByStatus(ListingStatus status);

    long countBySellerIdAndStatus(Long sellerId, ListingStatus status);

    @Query("select sum(l.viewCount) from Listing l where l.seller.id = :sellerId and l.status <> :excluded")
    Long sumViewsBySeller(@Param("sellerId") Long sellerId, @Param("excluded") ListingStatus excluded);

    @Modifying
    @Query("update Listing l set l.viewCount = l.viewCount + 1 where l.id = :id")
    void incrementViews(@Param("id") Long id);

    /** One row: [average, min, max, count]. Used by the rule-based price hint. */
    @Query("""
            select avg(l.price), min(l.price), max(l.price), count(l) from Listing l
            where l.category.id = :categoryId and l.itemCondition = :condition
              and l.status in :statuses and l.id <> :excludeId
            """)
    List<Object[]> priceStats(@Param("categoryId") Long categoryId,
                              @Param("condition") ItemCondition condition,
                              @Param("statuses") Collection<ListingStatus> statuses,
                              @Param("excludeId") Long excludeId);

    @Query("select l.category.name, count(l) from Listing l where l.status in :statuses group by l.category.name")
    List<Object[]> countByCategoryName(@Param("statuses") Collection<ListingStatus> statuses);

    @Query("select l.status, count(l) from Listing l where l.seller.id = :sellerId group by l.status")
    List<Object[]> countBySellerGroupedByStatus(@Param("sellerId") Long sellerId);
}
