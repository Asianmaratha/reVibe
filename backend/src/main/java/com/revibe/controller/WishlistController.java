package com.revibe.controller;

import com.revibe.dto.ListingDtos.ListingSummary;
import com.revibe.security.UserPrincipal;
import com.revibe.service.WishlistService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public List<ListingSummary> list(@AuthenticationPrincipal UserPrincipal me) {
        return wishlistService.list(me);
    }

    /** Only the ids, so product cards can colour their heart icon with one small request. */
    @GetMapping("/ids")
    public List<Long> ids(@AuthenticationPrincipal UserPrincipal me) {
        return wishlistService.ids(me);
    }

    @PostMapping("/{listingId}")
    public ResponseEntity<Void> add(@PathVariable Long listingId, @AuthenticationPrincipal UserPrincipal me) {
        wishlistService.add(listingId, me);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{listingId}")
    public ResponseEntity<Void> remove(@PathVariable Long listingId, @AuthenticationPrincipal UserPrincipal me) {
        wishlistService.remove(listingId, me);
        return ResponseEntity.noContent().build();
    }
}
