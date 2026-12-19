package com.revibe.specification;

import com.revibe.entity.Listing;
import com.revibe.enums.ItemCondition;
import com.revibe.enums.ListingStatus;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Builds the WHERE part of the listing search at runtime. Only the filters the user actually
 * provided are added, so one clean method handles every combination of filters.
 */
public final class ListingSpecification {

    private ListingSpecification() {
    }

    /** Public marketplace search: only ACTIVE listings. */
    public static Specification<Listing> publicSearch(String q, String categorySlug, BigDecimal minPrice,
                                                       BigDecimal maxPrice, ItemCondition condition, String location,
                                                       Long sellerId) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("status"), ListingStatus.ACTIVE));
            if (sellerId != null) {
                p.add(cb.equal(root.get("seller").get("id"), sellerId));
            }

            if (hasText(q)) {
                String like = "%" + escape(q.trim().toLowerCase()) + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(root.get("description")), like, '\\')));
            }
            if (hasText(categorySlug)) {
                p.add(cb.equal(root.get("category").get("slug"), categorySlug.trim()));
            }
            if (minPrice != null) {
                p.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                p.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            if (condition != null) {
                p.add(cb.equal(root.get("itemCondition"), condition));
            }
            if (hasText(location)) {
                p.add(cb.like(cb.lower(root.get("location")), "%" + escape(location.trim().toLowerCase()) + "%", '\\'));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    /** Admin moderation search: any status. */
    public static Specification<Listing> adminSearch(String q, ListingStatus status) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.notEqual(root.get("status"), ListingStatus.DELETED));
            if (status != null) {
                p.add(cb.equal(root.get("status"), status));
            }
            if (hasText(q)) {
                p.add(cb.like(cb.lower(root.get("title")), "%" + escape(q.trim().toLowerCase()) + "%", '\\'));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    /** Makes % and _ typed by the user behave like normal characters. */
    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
