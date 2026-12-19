package com.revibe.mapper;

import com.revibe.dto.ReviewDtos.ReviewResponse;
import com.revibe.entity.Review;

public final class ReviewMapper {

    private ReviewMapper() {
    }

    public static ReviewResponse toResponse(Review r) {
        return new ReviewResponse(r.getId(), r.getOrder().getId(), r.getOrder().getListing().getTitle(),
                r.getReviewer().getId(), r.getReviewer().getFullName(), r.getSeller().getId(),
                r.getSeller().getFullName(), r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
