package com.revibe.controller;

import com.revibe.dto.AuthDtos.UserResponse;
import com.revibe.dto.CommonDtos.MessageResponse;
import com.revibe.dto.CommonDtos.PageResponse;
import com.revibe.dto.ReviewDtos.ReviewResponse;
import com.revibe.dto.UserDtos.ChangePasswordRequest;
import com.revibe.dto.UserDtos.DashboardSummary;
import com.revibe.dto.UserDtos.PublicProfile;
import com.revibe.dto.UserDtos.UpdateProfileRequest;
import com.revibe.mapper.UserMapper;
import com.revibe.security.UserPrincipal;
import com.revibe.service.ReviewService;
import com.revibe.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final ReviewService reviewService;

    public UserController(UserService userService, ReviewService reviewService) {
        this.userService = userService;
        this.reviewService = reviewService;
    }

    @PutMapping("/me")
    public UserResponse updateProfile(@Valid @RequestBody UpdateProfileRequest req,
                                      @AuthenticationPrincipal UserPrincipal me) {
        return UserMapper.toResponse(userService.updateProfile(me.getId(), req));
    }

    @PutMapping("/me/password")
    public MessageResponse changePassword(@Valid @RequestBody ChangePasswordRequest req,
                                          @AuthenticationPrincipal UserPrincipal me) {
        userService.changePassword(me.getId(), req);
        return new MessageResponse("Password updated successfully.");
    }

    @GetMapping("/me/dashboard")
    public DashboardSummary dashboard(@AuthenticationPrincipal UserPrincipal me) {
        return userService.dashboard(me.getId());
    }

    /** Public seller page data (no email / phone). */
    @GetMapping("/{id}/profile")
    public PublicProfile profile(@PathVariable Long id) {
        return userService.publicProfile(id);
    }

    @GetMapping("/{id}/reviews")
    public PageResponse<ReviewResponse> reviews(@PathVariable Long id,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return reviewService.forSeller(id, page, size);
    }
}
