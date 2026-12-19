package com.revibe.controller;

import com.revibe.dto.ReviewDtos.ReviewRequest;
import com.revibe.dto.ReviewDtos.ReviewResponse;
import com.revibe.security.UserPrincipal;
import com.revibe.service.ReviewService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> create(@Valid @RequestBody ReviewRequest req,
                                                 @AuthenticationPrincipal UserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(req, me));
    }

    /** Public: latest good reviews for the home page. */
    @GetMapping("/featured")
    public List<ReviewResponse> featured() {
        return reviewService.featured();
    }

    /** Reviews I have written about sellers. */
    @GetMapping("/mine")
    public List<ReviewResponse> mine(@AuthenticationPrincipal UserPrincipal me) {
        return reviewService.writtenBy(me);
    }
}
