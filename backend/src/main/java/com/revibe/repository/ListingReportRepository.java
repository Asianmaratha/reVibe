package com.revibe.repository;

import com.revibe.entity.ListingReport;
import com.revibe.enums.ReportStatus;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ListingReportRepository extends JpaRepository<ListingReport, Long> {

    boolean existsByListingIdAndReporterId(Long listingId, Long reporterId);

    long countByListingIdAndStatus(Long listingId, ReportStatus status);

    long countByStatus(ReportStatus status);

    @Query("select r from ListingReport r where (:status is null or r.status = :status)")
    Page<ListingReport> findByOptionalStatus(@Param("status") ReportStatus status, Pageable pageable);

    /** Rows of [listingId, number of open reports]. */
    @Query("select r.listing.id, count(r) from ListingReport r where r.listing.id in :ids and r.status = :status group by r.listing.id")
    List<Object[]> openCounts(@Param("ids") Collection<Long> ids, @Param("status") ReportStatus status);
}
