package com.revibe.dto;

import com.revibe.enums.ListingStatus;
import com.revibe.enums.ReportStatus;
import com.revibe.enums.Role;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record AdminOverview(long totalUsers, long totalListings, long activeListings, long totalOrders,
                                long openReports, BigDecimal deliveredValue) {
    }

    public record AdminUserResponse(Long id, String fullName, String email, Role role, String city,
                                    boolean enabled, LocalDateTime createdAt) {
    }

    public record EnabledRequest(@NotNull(message = "enabled is required") Boolean enabled) {
    }

    /** riskFlags come from simple readable rules (see RuleBasedRiskChecker). They are not AI predictions. */
    public record AdminListingResponse(Long id, String title, java.math.BigDecimal price, String category,
                                       ListingStatus status, Long sellerId, String sellerName, String image,
                                       long openReports, List<String> riskFlags, LocalDateTime createdAt) {
    }

    public record ReportResponse(Long id, Long listingId, String listingTitle, ListingStatus listingStatus,
                                 Long reporterId, String reporterName, String reason, String details,
                                 ReportStatus status, LocalDateTime createdAt) {
    }

    public record ResolveReportRequest(@NotNull(message = "Status is required") ReportStatus status,
                                       boolean removeListing) {
    }

    public record AdminAnalytics(List<CommonDtos.MonthPoint> ordersByMonth, List<CommonDtos.NamedCount> signupsByMonth,
                                 List<CommonDtos.NamedCount> listingsByCategory,
                                 List<CommonDtos.NamedCount> ordersByStatus) {
    }

    public record ContactMessageResponse(Long id, String name, String email, String message, LocalDateTime createdAt) {
    }
}
