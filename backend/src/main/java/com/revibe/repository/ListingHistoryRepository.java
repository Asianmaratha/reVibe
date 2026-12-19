package com.revibe.repository;

import com.revibe.entity.ListingHistory;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ListingHistoryRepository extends JpaRepository<ListingHistory, Long> {

    List<ListingHistory> findByListingIdOrderByCreatedAtDesc(Long listingId);

    @Query("select h from ListingHistory h join fetch h.listing l join fetch h.changedBy where l.seller.id = :sellerId order by h.createdAt desc")
    List<ListingHistory> findForSeller(@Param("sellerId") Long sellerId, Pageable pageable);
}
