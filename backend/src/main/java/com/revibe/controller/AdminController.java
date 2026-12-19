package com.revibe.controller;

import com.revibe.dto.AdminDtos.AdminAnalytics;
import com.revibe.dto.AdminDtos.AdminListingResponse;
import com.revibe.dto.AdminDtos.AdminOverview;
import com.revibe.dto.AdminDtos.AdminUserResponse;
import com.revibe.dto.AdminDtos.ContactMessageResponse;
import com.revibe.dto.AdminDtos.EnabledRequest;
import com.revibe.dto.AdminDtos.ReportResponse;
import com.revibe.dto.AdminDtos.ResolveReportRequest;
import com.revibe.dto.CommonDtos.PageResponse;
import com.revibe.dto.ListingDtos.StatusRequest;
import com.revibe.dto.OrderDtos.OrderResponse;
import com.revibe.dto.ReviewDtos.ReviewResponse;
import com.revibe.enums.ListingStatus;
import com.revibe.enums.ReportStatus;
import com.revibe.security.UserPrincipal;
import com.revibe.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Every URL under /api/admin requires the ADMIN role (see SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/overview")
    public AdminOverview overview() {
        return adminService.overview();
    }

    @GetMapping("/users")
    public PageResponse<AdminUserResponse> users(@RequestParam(required = false) String q,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return adminService.users(q, page, size);
    }

    @PatchMapping("/users/{id}/enabled")
    public AdminUserResponse setEnabled(@PathVariable Long id, @Valid @RequestBody EnabledRequest req,
                                        @AuthenticationPrincipal UserPrincipal admin) {
        return adminService.setUserEnabled(id, req.enabled(), admin);
    }

    @GetMapping("/listings")
    public PageResponse<AdminListingResponse> listings(@RequestParam(required = false) String q,
                                                       @RequestParam(required = false) ListingStatus status,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return adminService.listings(q, status, page, size);
    }

    @PatchMapping("/listings/{id}/status")
    public ResponseEntity<Void> moderate(@PathVariable Long id, @Valid @RequestBody StatusRequest req,
                                         @AuthenticationPrincipal UserPrincipal admin) {
        adminService.moderateListing(id, req.status(), admin);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/orders")
    public PageResponse<OrderResponse> orders(@RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size,
                                              @AuthenticationPrincipal UserPrincipal admin) {
        return adminService.orders(page, size, admin);
    }

    @GetMapping("/reviews")
    public PageResponse<ReviewResponse> reviews(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return adminService.reviews(page, size);
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> deleteReview(@PathVariable Long id) {
        adminService.deleteReview(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reports")
    public PageResponse<ReportResponse> reports(@RequestParam(required = false) ReportStatus status,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return adminService.reports(status, page, size);
    }

    @PatchMapping("/reports/{id}")
    public ReportResponse resolveReport(@PathVariable Long id, @Valid @RequestBody ResolveReportRequest req,
                                        @AuthenticationPrincipal UserPrincipal admin) {
        return adminService.resolveReport(id, req, admin);
    }

    @GetMapping("/messages")
    public List<ContactMessageResponse> messages() {
        return adminService.messages();
    }

    @GetMapping("/analytics")
    public AdminAnalytics analytics() {
        return adminService.analytics();
    }
}
