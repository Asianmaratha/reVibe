package com.revibe.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class UserDtos {

    private UserDtos() {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 100, message = "Full name must be 2 to 100 characters")
            String fullName,

            @Pattern(regexp = "^$|^[0-9+\\- ]{7,20}$", message = "Enter a valid phone number")
            String phone,

            @Size(max = 100, message = "City is too long")
            String city) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,

            @NotBlank(message = "New password is required")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$",
                    message = "Password must be 8-72 characters and contain a letter and a number")
            String newPassword) {
    }

    /** What anyone may see about a seller. No email, no phone. */
    public record PublicProfile(Long id, String fullName, String city, LocalDateTime memberSince,
                                double averageRating, long reviewCount, long activeListings) {
    }

    /** Numbers for the user dashboard cards. */
    public record DashboardSummary(long myListings, long activeListings, long purchases, long openSales,
                                   long wishlistItems, long reviewsWritten) {
    }
}
