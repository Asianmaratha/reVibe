package com.revibe.service;

import com.revibe.dto.OrderDtos.OrderRequest;
import com.revibe.dto.OrderDtos.OrderResponse;
import com.revibe.entity.Listing;
import com.revibe.entity.Order;
import com.revibe.entity.User;
import com.revibe.enums.ChangeType;
import com.revibe.enums.ListingStatus;
import com.revibe.enums.NotificationType;
import com.revibe.enums.OrderStatus;
import com.revibe.exception.BadRequestException;
import com.revibe.exception.ConflictException;
import com.revibe.exception.ForbiddenException;
import com.revibe.exception.ResourceNotFoundException;
import com.revibe.mapper.OrderMapper;
import com.revibe.repository.ListingRepository;
import com.revibe.repository.OrderRepository;
import com.revibe.repository.UserRepository;
import com.revibe.security.UserPrincipal;
import java.math.RoundingMode;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orders use Cash on Delivery / offline payment. No online payment is simulated.
 * Flow: PENDING -> CONFIRMED -> SHIPPED -> DELIVERED. An order can be CANCELLED before delivery.
 */
@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.of(
            OrderStatus.PENDING, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, EnumSet.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED),
            OrderStatus.DELIVERED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class));

    private final OrderRepository orderRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final HistoryService historyService;
    private final OrderMapper mapper;
    private final NotificationService notifications;

    public OrderService(OrderRepository orderRepository, ListingRepository listingRepository,
                        UserRepository userRepository, HistoryService historyService, OrderMapper mapper,
                        NotificationService notifications) {
        this.orderRepository = orderRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.historyService = historyService;
        this.mapper = mapper;
        this.notifications = notifications;
    }

    /**
     * The whole method is ONE database transaction. The listing row is locked with SELECT ... FOR UPDATE, so if
     * two buyers click "Buy now" at the same moment, the second one waits, then sees the listing is no longer
     * ACTIVE and gets a 409 Conflict. The @Version column on Listing is a second safety net.
     */
    @Transactional
    public OrderResponse create(OrderRequest req, UserPrincipal me) {
        Listing listing = listingRepository.findByIdForUpdate(req.listingId())
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
        if (listing.getSeller().getId().equals(me.getId())) {
            throw new BadRequestException("You cannot buy your own listing.");
        }
        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ConflictException("Sorry, this product is no longer available.");
        }
        User buyer = userRepository.getReferenceById(me.getId());
        Order order = new Order();
        order.setListing(listing);
        order.setBuyer(buyer);
        order.setSeller(listing.getSeller());
        order.setPriceAtPurchase(listing.getPrice());
        order.setStatus(OrderStatus.PENDING);
        order.setDeliveryAddress(req.deliveryAddress().trim());
        order.setBuyerPhone(req.buyerPhone().trim());
        order.setNote(req.note() == null || req.note().isBlank() ? null : req.note().trim());
        orderRepository.save(order);

        listing.setStatus(ListingStatus.RESERVED);
        historyService.record(listing, buyer, ChangeType.STATUS_CHANGED,
                HistoryService.map("status", ListingStatus.ACTIVE.name()),
                HistoryService.map("status", ListingStatus.RESERVED.name(), "orderId", order.getId()));

        String title = listing.getTitle();
        notifications.send(me.getId(), NotificationType.ORDER_PLACED, "Order placed",
                "Your order for \"" + title + "\" (" + money(order) + ") is placed. You pay cash on delivery. "
                        + "We will tell you when the seller confirms it.", "/orders/purchases");
        notifications.send(listing.getSeller().getId(), NotificationType.NEW_ORDER, "New order received",
                me.getFullName() + " wants to buy \"" + title + "\" for " + money(order)
                        + ". Please confirm the order.", "/seller/pending");
        return mapper.toResponse(order, me.getId());
    }

    public List<OrderResponse> myPurchases(UserPrincipal me) {
        return mapper.toResponses(orderRepository.findByBuyerIdOrderByCreatedAtDesc(me.getId()), me.getId());
    }

    public List<OrderResponse> mySales(UserPrincipal me) {
        return mapper.toResponses(orderRepository.findBySellerIdOrderByCreatedAtDesc(me.getId()), me.getId());
    }

    public OrderResponse get(Long id, UserPrincipal me) {
        Order o = orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found."));
        boolean involved = o.getBuyer().getId().equals(me.getId()) || o.getSeller().getId().equals(me.getId());
        if (!involved && !me.isAdmin()) {
            // 404 instead of 403 so other people's order ids cannot be probed
            throw new ResourceNotFoundException("Order not found.");
        }
        return mapper.toResponse(o, me.getId());
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus target, UserPrincipal me) {
        Order o = orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found."));
        boolean isBuyer = o.getBuyer().getId().equals(me.getId());
        boolean isSeller = o.getSeller().getId().equals(me.getId());
        if (!isBuyer && !isSeller && !me.isAdmin()) {
            throw new ResourceNotFoundException("Order not found.");
        }
        OrderStatus current = o.getStatus();
        if (!NEXT.get(current).contains(target)) {
            throw new ConflictException("An order that is " + current + " cannot be changed to " + target + ".");
        }
        // The seller (or an admin) moves the order forward. The buyer may only cancel early.
        boolean allowed = isSeller || me.isAdmin()
                || (isBuyer && target == OrderStatus.CANCELLED && (current == OrderStatus.PENDING || current == OrderStatus.CONFIRMED));
        if (!allowed) {
            throw new ForbiddenException("You are not allowed to make this change to the order.");
        }

        o.setStatus(target);
        Listing listing = listingRepository.findByIdForUpdate(o.getListing().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
        User actor = userRepository.getReferenceById(me.getId());
        if (target == OrderStatus.CANCELLED && listing.getStatus() == ListingStatus.RESERVED) {
            listing.setStatus(ListingStatus.ACTIVE);
            historyService.record(listing, actor, ChangeType.STATUS_CHANGED,
                    HistoryService.map("status", ListingStatus.RESERVED.name()),
                    HistoryService.map("status", ListingStatus.ACTIVE.name(), "reason", "order " + o.getId() + " cancelled"));
        } else if (target == OrderStatus.DELIVERED && listing.getStatus() == ListingStatus.RESERVED) {
            listing.setStatus(ListingStatus.SOLD);
            historyService.record(listing, actor, ChangeType.STATUS_CHANGED,
                    HistoryService.map("status", ListingStatus.RESERVED.name()),
                    HistoryService.map("status", ListingStatus.SOLD.name(), "reason", "order " + o.getId() + " delivered"));
        }
        notifyStatusChange(o, listing.getTitle(), target, isBuyer, isSeller);
        return mapper.toResponse(o, me.getId());
    }

    /** Tells the other side (and the buyer for every step) what just happened to the order. */
    private void notifyStatusChange(Order o, String title, OrderStatus target, boolean actorIsBuyer, boolean actorIsSeller) {
        Long buyerId = o.getBuyer().getId();
        Long sellerId = o.getSeller().getId();
        switch (target) {
            case CONFIRMED -> notifications.send(buyerId, NotificationType.ORDER_CONFIRMED, "Order confirmed",
                    "The seller confirmed your order for \"" + title + "\". It will be shipped soon.", "/orders/purchases");
            case SHIPPED -> notifications.send(buyerId, NotificationType.ORDER_SHIPPED, "Order shipped",
                    "Your order for \"" + title + "\" is on its way. Estimated delivery: 3 to 5 days. "
                            + "Please keep " + money(o) + " ready in cash.", "/orders/purchases");
            case DELIVERED -> {
                notifications.send(buyerId, NotificationType.ORDER_DELIVERED, "Order delivered",
                        "Your order for \"" + title + "\" was marked as delivered. Please rate the seller.",
                        "/orders/purchases");
                notifications.send(sellerId, NotificationType.SALE_COMPLETED, "Sale completed",
                        "\"" + title + "\" was delivered. You earned " + money(o) + ".", "/orders/sales");
            }
            case CANCELLED -> {
                if (actorIsBuyer) {
                    notifications.send(sellerId, NotificationType.ORDER_CANCELLED, "Order cancelled",
                            "The buyer cancelled the order for \"" + title + "\". Your listing is active again.",
                            "/orders/sales");
                } else if (actorIsSeller) {
                    notifications.send(buyerId, NotificationType.ORDER_CANCELLED, "Order cancelled",
                            "The seller cancelled your order for \"" + title + "\". You were not charged.",
                            "/orders/purchases");
                } else {
                    notifications.send(buyerId, NotificationType.ORDER_CANCELLED, "Order cancelled",
                            "Your order for \"" + title + "\" was cancelled by support.", "/orders/purchases");
                    notifications.send(sellerId, NotificationType.ORDER_CANCELLED, "Order cancelled",
                            "The order for \"" + title + "\" was cancelled by support.", "/orders/sales");
                }
            }
            default -> { }
        }
    }

    private static String money(Order o) {
        return "Rs. " + o.getPriceAtPurchase().setScale(0, RoundingMode.HALF_UP).toPlainString();
    }
}
