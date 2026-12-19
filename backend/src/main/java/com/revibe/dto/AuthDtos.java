package com.revibe.dto;

import com.revibe.enums.OtpChannel;
import com.revibe.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 100, message = "Full name must be 2 to 100 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            @Size(max = 150, message = "Email is too long")
            String email,

            @NotBlank(message = "Password is required")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$",
                    message = "Password must be 8-72 characters and contain a letter and a number")
            String password,

            // optional while SMS verification is switched off (app.otp.phone-verification-enabled=false)
            @Pattern(regexp = "^$|^(\\+91[\\- ]?|91[\\- ]?|0)?[6-9]\\d{9}$",
                    message = "Enter a valid 10-digit Indian mobile number")
            String phone,

            @Size(max = 100, message = "City is too long")
            String city) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,
            @NotBlank(message = "Password is required") String password) {
    }

    public record UserResponse(Long id, String fullName, String email, Role role, String phone, String city,
                               String avatarUrl, LocalDateTime createdAt) {
    }

    /** Sent after sign-up. The account exists but cannot log in until both codes are verified. */
    public record RegistrationResponse(boolean verificationRequired, String email, String maskedEmail,
                                       String maskedPhone) {
    }

    public record VerifyOtpRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,
            @NotBlank(message = "Enter the 6-digit code")
            @Pattern(regexp = "^\\d{6}$", message = "Enter the 6-digit code") String otp) {
    }

    public record ResendOtpRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,
            @NotNull(message = "Choose EMAIL or PHONE") OtpChannel channel) {
    }

    /** user and token are filled only on the request that finishes the verification (it also logs the user in). */
    public record VerificationResponse(boolean emailVerified, boolean phoneVerified, boolean completed,
                                       UserResponse user, String token) {
    }

    /** token is only filled in the dev profile (for Postman). Browsers use the HttpOnly cookie. */
    public record AuthResponse(UserResponse user, String token) {
    }
}
