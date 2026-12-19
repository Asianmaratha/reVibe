package com.revibe.dto;

import com.revibe.enums.ListingStatus;
import java.math.BigDecimal;
import java.util.List;

public final class SellerDtos {

    private SellerDtos() {
    }

    public record SellerOverview(long activeListings, long soldProducts, long pendingOrders, BigDecimal totalRevenue,
                                 long totalViews, double averageRating, long reviewCount) {
    }

    public record SellerAnalytics(List<CommonDtos.MonthPoint> monthly, List<CommonDtos.NamedCount> listingsByStatus) {
    }

    public record ListingPerformance(Long listingId, String title, String image, ListingStatus status,
                                     int views, long wishlistCount, long orders, BigDecimal price) {
    }
}
