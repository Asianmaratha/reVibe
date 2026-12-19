package com.revibe.dto;

import com.revibe.enums.ItemCondition;
import com.revibe.enums.ListingStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ListingDtos {

    private ListingDtos() {
    }

    public record ListingRequest(
            @NotBlank(message = "Title is required")
            @Size(min = 5, max = 150, message = "Title must be 5 to 150 characters")
            String title,

            @NotBlank(message = "Description is required")
            @Size(min = 20, max = 2000, message = "Description must be 20 to 2000 characters")
            String description,

            @NotNull(message = "Please select a category")
            Long categoryId,

            @NotNull(message = "Price is required")
            @DecimalMin(value = "1.00", message = "Price must be at least 1")
            @Digits(integer = 10, fraction = 2, message = "Price can have at most 2 decimal places")
            BigDecimal price,

            @DecimalMin(value = "1.00", message = "Original price must be at least 1")
            @Digits(integer = 10, fraction = 2, message = "Original price can have at most 2 decimal places")
            BigDecimal originalPrice,

            @NotNull(message = "Please select the condition")
            ItemCondition condition,

            @NotBlank(message = "Location is required")
            @Size(max = 100, message = "Location is too long")
            String location,

            @NotEmpty(message = "Add at least one image")
            @Size(max = 8, message = "You can add up to 8 images")
            List<@NotBlank String> imageUrls) {
    }

    public record StatusRequest(@NotNull(message = "Status is required") ListingStatus status) {
    }

    public record ReportRequest(
            @NotBlank(message = "Please select a reason") @Size(max = 60) String reason,
            @Size(max = 1000, message = "Details are too long") String details) {
    }

    public record ImageUploadResponse(List<String> urls) {
    }

    /** Card data: everything a product card needs. */
    public record ListingSummary(Long id, String title, BigDecimal price, BigDecimal originalPrice,
                                 Integer discountPercent, ItemCondition condition, String location,
                                 ListingStatus status, String primaryImage, String categoryName, String categorySlug,
                                 Long sellerId, String sellerName, double sellerRating, long sellerReviewCount,
                                 int viewCount, LocalDateTime createdAt) {
    }

    public record SellerInfo(Long id, String fullName, String city, LocalDateTime memberSince,
                             double averageRating, long reviewCount,
                             String contactEmail, String contactPhone) {
    }

    public record ListingDetail(Long id, String title, String description, BigDecimal price,
                                BigDecimal originalPrice, Integer discountPercent, ItemCondition condition,
                                String location, ListingStatus status, List<String> images,
                                Long categoryId, String categoryName, String categorySlug,
                                SellerInfo seller, int viewCount, long wishlistCount, boolean wishlisted,
                                boolean owner, boolean canBuy, LocalDateTime createdAt, LocalDateTime updatedAt) {
    }

    public record HistoryEntry(Long id, Long listingId, String listingTitle, String changeType, String changedBy,
                               String oldValues, String newValues, LocalDateTime createdAt) {
    }

    /** Rule-based price hint (an average of similar listings). This is NOT an AI model. */
    public record PriceInsight(String method, BigDecimal averagePrice, BigDecimal minPrice, BigDecimal maxPrice,
                               long sampleSize, String verdict, String note) {
    }
}
