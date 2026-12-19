package com.revibe.mapper;

import com.revibe.dto.OrderDtos.OrderResponse;
import com.revibe.entity.Order;
import com.revibe.enums.OrderStatus;
import com.revibe.repository.ReviewRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    private final ReviewRepository reviewRepository;

    public OrderMapper(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    public List<OrderResponse> toResponses(List<Order> orders, Long viewerId) {
        if (orders.isEmpty()) {
            return List.of();
        }
        Set<Long> reviewed = new HashSet<>(reviewRepository.reviewedOrderIds(orders.stream().map(Order::getId).toList()));
        return orders.stream().map(o -> toResponse(o, viewerId, reviewed.contains(o.getId()))).toList();
    }

    public OrderResponse toResponse(Order o, Long viewerId) {
        return toResponse(o, viewerId, reviewRepository.existsByOrderId(o.getId()));
    }

    private OrderResponse toResponse(Order o, Long viewerId, boolean reviewed) {
        boolean canReview = !reviewed && o.getStatus() == OrderStatus.DELIVERED
                && viewerId != null && viewerId.equals(o.getBuyer().getId());
        return new OrderResponse(o.getId(), o.getListing().getId(), o.getListing().getTitle(),
                o.getListing().primaryImageUrl(), o.getPriceAtPurchase(), o.getStatus(), "Cash on Delivery",
                o.getBuyer().getId(), o.getBuyer().getFullName(), o.getSeller().getId(), o.getSeller().getFullName(),
                o.getDeliveryAddress(), o.getBuyerPhone(), o.getNote(), reviewed, canReview,
                o.getCreatedAt(), o.getUpdatedAt());
    }
}
