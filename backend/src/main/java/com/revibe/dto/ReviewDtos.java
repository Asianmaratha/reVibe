package com.revibe.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class ReviewDtos {

    private ReviewDtos() {
    }

    public record ReviewRequest(
            @NotNull(message = "Order is required") Long orderId,
            @NotNull(message = "Rating is required")
            @Min(value = 1, message = "Rating must be between 1 and 5")
            @Max(value = 5, message = "Rating must be between 1 and 5")
            Integer rating,
            @Size(max = 1000, message = "Review is too long") String comment) {
    }

    public record ReviewResponse(Long id, Long orderId, String listingTitle, Long reviewerId, String reviewerName,
                                 Long sellerId, String sellerName, int rating, String comment,
                                 LocalDateTime createdAt) {
    }
}
