package com.revibe.service;

import com.revibe.dto.CommonDtos.PageResponse;
import com.revibe.dto.ReviewDtos.ReviewRequest;
import com.revibe.dto.ReviewDtos.ReviewResponse;
import com.revibe.entity.Order;
import com.revibe.entity.Review;
import com.revibe.enums.OrderStatus;
import com.revibe.exception.ConflictException;
import com.revibe.exception.ForbiddenException;
import com.revibe.exception.ResourceNotFoundException;
import com.revibe.mapper.ReviewMapper;
import com.revibe.repository.OrderRepository;
import com.revibe.repository.ReviewRepository;
import com.revibe.repository.UserRepository;
import com.revibe.security.UserPrincipal;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final NotificationService notifications;

    public ReviewService(ReviewRepository reviewRepository, OrderRepository orderRepository,
                         UserRepository userRepository, NotificationService notifications) {
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
    }

    /** Only the buyer of a DELIVERED order may review the seller, once per order. */
    @Transactional
    public ReviewResponse create(ReviewRequest req, UserPrincipal me) {
        Order order = orderRepository.findById(req.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
        if (!order.getBuyer().getId().equals(me.getId())) {
            throw new ForbiddenException("Only the buyer of this order can write a review.");
        }
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new ConflictException("You can review the seller only after the order is delivered.");
        }
        if (reviewRepository.existsByOrderId(order.getId())) {
            throw new ConflictException("You have already reviewed this order.");
        }
        Review r = new Review();
        r.setOrder(order);
        r.setReviewer(userRepository.getReferenceById(me.getId()));
        r.setSeller(order.getSeller());
        r.setRating(req.rating());
        r.setComment(req.comment() == null || req.comment().isBlank() ? null : req.comment().trim());
        reviewRepository.save(r);
        notifications.send(order.getSeller().getId(), com.revibe.enums.NotificationType.NEW_REVIEW, "New review",
                me.getFullName() + " rated you " + req.rating() + "/5 for \"" + order.getListing().getTitle() + "\".",
                "/seller/reviews");
        return ReviewMapper.toResponse(r);
    }

    public PageResponse<ReviewResponse> forSeller(Long sellerId, int page, int size) {
        if (!userRepository.existsById(sellerId)) {
            throw new ResourceNotFoundException("User not found.");
        }
        var result = reviewRepository.findBySellerIdOrderByCreatedAtDesc(sellerId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return PageResponse.from(result, ReviewMapper::toResponse);
    }

    /** Newest good reviews (4 stars or more) for the home page. Real data only, nothing invented. */
    public List<ReviewResponse> featured() {
        return reviewRepository.findByRatingGreaterThanEqualOrderByCreatedAtDesc(4, PageRequest.of(0, 3)).stream()
                .map(ReviewMapper::toResponse).toList();
    }

    public List<ReviewResponse> writtenBy(UserPrincipal me) {
        return reviewRepository.findByReviewerIdOrderByCreatedAtDesc(me.getId()).stream()
                .map(ReviewMapper::toResponse).toList();
    }
}
