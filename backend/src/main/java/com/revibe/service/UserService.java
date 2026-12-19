package com.revibe.service;

import com.revibe.dto.UserDtos.ChangePasswordRequest;
import com.revibe.dto.UserDtos.DashboardSummary;
import com.revibe.dto.UserDtos.PublicProfile;
import com.revibe.dto.UserDtos.UpdateProfileRequest;
import com.revibe.entity.User;
import com.revibe.enums.ListingStatus;
import com.revibe.enums.OrderStatus;
import com.revibe.exception.BadRequestException;
import com.revibe.exception.ResourceNotFoundException;
import com.revibe.repository.ListingRepository;
import com.revibe.repository.OrderRepository;
import com.revibe.repository.ReviewRepository;
import com.revibe.repository.UserRepository;
import com.revibe.repository.WishlistItemRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean phoneVerificationEnabled;

    public UserService(UserRepository userRepository, ListingRepository listingRepository,
                       OrderRepository orderRepository, ReviewRepository reviewRepository,
                       WishlistItemRepository wishlistItemRepository, PasswordEncoder passwordEncoder,
                       @org.springframework.beans.factory.annotation.Value("${app.otp.phone-verification-enabled:false}") boolean phoneVerificationEnabled) {
        this.phoneVerificationEnabled = phoneVerificationEnabled;
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.orderRepository = orderRepository;
        this.reviewRepository = reviewRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User get(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    @Transactional
    public User updateProfile(Long userId, UpdateProfileRequest req) {
        User u = get(userId);
        u.setFullName(req.fullName().trim());
        String requestedPhone = AuthService.blankToNull(req.phone());
        if (phoneVerificationEnabled && u.getPhone() != null && !u.getPhone().isBlank()) {
            // the number was verified with an SMS code at sign-up, so it cannot be replaced by an unverified one
            if (requestedPhone == null
                    || !AuthService.last10Digits(requestedPhone).equals(AuthService.last10Digits(u.getPhone()))) {
                throw new BadRequestException("Your verified mobile number cannot be changed here.");
            }
        } else {
            u.setPhone(requestedPhone); // old accounts that never had a number
        }
        u.setCity(AuthService.blankToNull(req.city()));
        return u;
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User u = get(userId);
        if (!passwordEncoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(req.newPassword(), u.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password.");
        }
        u.setPasswordHash(passwordEncoder.encode(req.newPassword()));
    }

    public PublicProfile publicProfile(Long id) {
        User u = get(id);
        if (!u.isEnabled()) {
            throw new ResourceNotFoundException("User not found.");
        }
        Double avg = reviewRepository.averageRating(id);
        double rounded = avg == null ? 0 : Math.round(avg * 10.0) / 10.0;
        return new PublicProfile(u.getId(), u.getFullName(), u.getCity(), u.getCreatedAt(), rounded,
                reviewRepository.countBySellerId(id), listingRepository.countBySellerIdAndStatus(id, ListingStatus.ACTIVE));
    }

    public DashboardSummary dashboard(Long userId) {
        long total = listingRepository.findBySellerIdAndStatusNotOrderByCreatedAtDesc(userId, ListingStatus.DELETED).size();
        return new DashboardSummary(
                total,
                listingRepository.countBySellerIdAndStatus(userId, ListingStatus.ACTIVE),
                orderRepository.countByBuyerId(userId),
                orderRepository.countBySellerIdAndStatusIn(userId,
                        List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPED)),
                wishlistItemRepository.countForUser(userId),
                reviewRepository.countByReviewerId(userId));
    }
}
