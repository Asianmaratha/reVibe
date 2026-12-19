package com.revibe.insight;

import com.revibe.entity.Listing;
import com.revibe.enums.ListingStatus;
import com.revibe.repository.ListingRepository;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/** Same category, closest price first. Simple and predictable, not machine learning. */
@Component
public class CategoryRecommendationProvider implements RecommendationProvider {

    private final ListingRepository listingRepository;

    public CategoryRecommendationProvider(ListingRepository listingRepository) {
        this.listingRepository = listingRepository;
    }

    @Override
    public List<Listing> similarTo(Listing l, int limit) {
        List<Listing> candidates = listingRepository.findByCategoryIdAndStatusAndIdNot(
                l.getCategory().getId(), ListingStatus.ACTIVE, l.getId(), PageRequest.of(0, 40));
        return candidates.stream()
                .sorted(Comparator.comparing((Listing c) -> c.getPrice().subtract(l.getPrice()).abs())
                        .thenComparing(Comparator.comparing(Listing::getCreatedAt).reversed()))
                .limit(limit)
                .toList();
    }
}
