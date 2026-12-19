package com.revibe.mapper;

import com.revibe.dto.ListingDtos.ListingDetail;
import com.revibe.dto.ListingDtos.ListingSummary;
import com.revibe.dto.ListingDtos.SellerInfo;
import com.revibe.entity.Listing;
import com.revibe.entity.ListingImage;
import com.revibe.entity.User;
import com.revibe.repository.ReviewRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Converts Listing entities to the JSON shapes the React app uses. Call it inside a transaction (lazy loading). */
@Component
public class ListingMapper {

    public record RatingStat(double average, long count) {
        static final RatingStat NONE = new RatingStat(0, 0);
    }

    private final ReviewRepository reviewRepository;

    public ListingMapper(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    public Map<Long, RatingStat> ratingsFor(Collection<Long> sellerIds) {
        Map<Long, RatingStat> result = new HashMap<>();
        if (sellerIds.isEmpty()) {
            return result;
        }
        for (Object[] row : reviewRepository.statsForSellers(sellerIds)) {
            double avg = Math.round(((Number) row[1]).doubleValue() * 10.0) / 10.0;
            result.put((Long) row[0], new RatingStat(avg, ((Number) row[2]).longValue()));
        }
        return result;
    }

    public RatingStat ratingFor(Long sellerId) {
        return ratingsFor(List.of(sellerId)).getOrDefault(sellerId, RatingStat.NONE);
    }

    public List<ListingSummary> toSummaries(List<Listing> listings) {
        Map<Long, RatingStat> ratings = ratingsFor(listings.stream().map(l -> l.getSeller().getId()).distinct().toList());
        return listings.stream().map(l -> toSummary(l, ratings)).toList();
    }

    public ListingSummary toSummary(Listing l, Map<Long, RatingStat> ratings) {
        RatingStat rs = ratings.getOrDefault(l.getSeller().getId(), RatingStat.NONE);
        return new ListingSummary(l.getId(), l.getTitle(), l.getPrice(), l.getOriginalPrice(),
                discountPercent(l.getPrice(), l.getOriginalPrice()), l.getItemCondition(), l.getLocation(),
                l.getStatus(), l.primaryImageUrl(), l.getCategory().getName(), l.getCategory().getSlug(),
                l.getSeller().getId(), l.getSeller().getFullName(), rs.average(), rs.count(),
                l.getViewCount(), l.getCreatedAt());
    }

    public ListingDetail toDetail(Listing l, Long viewerId, boolean viewerIsLoggedIn, boolean wishlisted,
                                  long wishlistCount) {
        User s = l.getSeller();
        RatingStat rs = ratingFor(s.getId());
        boolean owner = viewerId != null && viewerId.equals(s.getId());
        // Contact details are only shown to logged-in users (helps against scraping)
        SellerInfo seller = new SellerInfo(s.getId(), s.getFullName(), s.getCity(), s.getCreatedAt(),
                rs.average(), rs.count(),
                viewerIsLoggedIn ? s.getEmail() : null, viewerIsLoggedIn ? s.getPhone() : null);
        boolean canBuy = !owner && l.getStatus() == com.revibe.enums.ListingStatus.ACTIVE;
        return new ListingDetail(l.getId(), l.getTitle(), l.getDescription(), l.getPrice(), l.getOriginalPrice(),
                discountPercent(l.getPrice(), l.getOriginalPrice()), l.getItemCondition(), l.getLocation(),
                l.getStatus(), l.getImages().stream().map(ListingImage::getImageUrl).toList(),
                l.getCategory().getId(), l.getCategory().getName(), l.getCategory().getSlug(), seller,
                l.getViewCount(), wishlistCount, wishlisted, owner, canBuy, l.getCreatedAt(), l.getUpdatedAt());
    }

    public static Integer discountPercent(BigDecimal price, BigDecimal original) {
        if (original == null || price == null || original.compareTo(price) <= 0) {
            return null;
        }
        return original.subtract(price).multiply(BigDecimal.valueOf(100))
                .divide(original, 0, RoundingMode.HALF_UP).intValue();
    }
}
