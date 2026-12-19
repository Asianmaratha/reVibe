package com.revibe.dto;

import com.revibe.enums.OrderStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record OrderRequest(
            @NotNull(message = "Listing is required") Long listingId,

            @NotBlank(message = "Delivery address is required")
            @Size(min = 10, max = 500, message = "Address must be 10 to 500 characters")
            String deliveryAddress,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "Enter a valid phone number")
            String buyerPhone,

            @Size(max = 500, message = "Note is too long") String note) {
    }

    public record OrderStatusRequest(@NotNull(message = "Status is required") OrderStatus status) {
    }

    public record OrderResponse(Long id, Long listingId, String listingTitle, String listingImage,
                                BigDecimal price, OrderStatus status, String paymentMethod,
                                Long buyerId, String buyerName, Long sellerId, String sellerName,
                                String deliveryAddress, String buyerPhone, String note,
                                boolean reviewed, boolean canReview, LocalDateTime createdAt, LocalDateTime updatedAt) {
    }
}
