package com.revibe.controller;

import com.revibe.dto.ListingDtos.HistoryEntry;
import com.revibe.dto.SellerDtos.ListingPerformance;
import com.revibe.dto.SellerDtos.SellerAnalytics;
import com.revibe.dto.SellerDtos.SellerOverview;
import com.revibe.security.UserPrincipal;
import com.revibe.service.SellerService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Every registered user can sell, so these endpoints only need a logged-in user. */
@RestController
@RequestMapping("/api/seller")
public class SellerController {

    private final SellerService sellerService;

    public SellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping("/overview")
    public SellerOverview overview(@AuthenticationPrincipal UserPrincipal me) {
        return sellerService.overview(me);
    }

    @GetMapping("/analytics")
    public SellerAnalytics analytics(@AuthenticationPrincipal UserPrincipal me) {
        return sellerService.analytics(me);
    }

    @GetMapping("/performance")
    public List<ListingPerformance> performance(@AuthenticationPrincipal UserPrincipal me) {
        return sellerService.performance(me);
    }

    @GetMapping("/history")
    public List<HistoryEntry> history(@AuthenticationPrincipal UserPrincipal me) {
        return sellerService.history(me);
    }
}
