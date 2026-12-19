package com.revibe.repository;

import com.revibe.entity.Category;
import com.revibe.enums.ListingStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findBySlug(String slug);

    /** Rows of [categoryId, number of listings with the given status]. */
    @Query("select l.category.id, count(l) from Listing l where l.status = :status group by l.category.id")
    List<Object[]> countListingsByCategory(@Param("status") ListingStatus status);
}
