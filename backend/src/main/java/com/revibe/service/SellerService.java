package com.revibe.service;

import com.revibe.dto.CommonDtos.MonthPoint;
import com.revibe.dto.CommonDtos.NamedCount;
import com.revibe.dto.ListingDtos.HistoryEntry;
import com.revibe.dto.SellerDtos.ListingPerformance;
import com.revibe.dto.SellerDtos.SellerAnalytics;
import com.revibe.dto.SellerDtos.SellerOverview;
import com.revibe.entity.Listing;
import com.revibe.enums.ListingStatus;
import com.revibe.enums.OrderStatus;
import com.revibe.repository.ListingHistoryRepository;
import com.revibe.repository.ListingRepository;
import com.revibe.repository.OrderRepository;
import com.revibe.repository.ReviewRepository;
import com.revibe.repository.WishlistItemRepository;
import com.revibe.security.UserPrincipal;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Numbers for the seller dashboard. Everything is calculated for the logged-in user only. */
@Service
@Transactional(readOnly = true)
public class SellerService {

    static final List<OrderStatus> OPEN = List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPED);
    static final List<OrderStatus> COUNTED = List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPED,
            OrderStatus.DELIVERED);

    private final ListingRepository listingRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final ListingHistoryRepository historyRepository;

    public SellerService(ListingRepository listingRepository, OrderRepository orderRepository,
                         ReviewRepository reviewRepository, WishlistItemRepository wishlistItemRepository,
                         ListingHistoryRepository historyRepository) {
        this.listingRepository = listingRepository;
        this.orderRepository = orderRepository;
        this.reviewRepository = reviewRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.historyRepository = historyRepository;
    }

    public SellerOverview overview(UserPrincipal me) {
        Long id = me.getId();
        Double avg = reviewRepository.averageRating(id);
        Long views = listingRepository.sumViewsBySeller(id, ListingStatus.DELETED);
        return new SellerOverview(
                listingRepository.countBySellerIdAndStatus(id, ListingStatus.ACTIVE),
                listingRepository.countBySellerIdAndStatus(id, ListingStatus.SOLD),
                orderRepository.countBySellerIdAndStatusIn(id, OPEN),
                orElseZero(orderRepository.sumBySellerAndStatus(id, OrderStatus.DELIVERED)),
                views == null ? 0 : views,
                avg == null ? 0 : Math.round(avg * 10.0) / 10.0,
                reviewRepository.countBySellerId(id));
    }

    public SellerAnalytics analytics(UserPrincipal me) {
        YearMonth start = YearMonth.now().minusMonths(5);
        LocalDateTime from = start.atDay(1).atStartOfDay();
        Map<YearMonth, long[]> counts = new HashMap<>();
        Map<YearMonth, BigDecimal> revenue = new HashMap<>();
        for (Object[] row : orderRepository.monthlyForSeller(me.getId(), COUNTED, from)) {
            YearMonth ym = YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue());
            counts.put(ym, new long[]{((Number) row[2]).longValue()});
            revenue.put(ym, new BigDecimal(row[3].toString()));
        }
        List<MonthPoint> months = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            YearMonth ym = start.plusMonths(i);
            months.add(new MonthPoint(label(ym), counts.containsKey(ym) ? counts.get(ym)[0] : 0,
                    revenue.getOrDefault(ym, BigDecimal.ZERO)));
        }
        List<NamedCount> byStatus = new ArrayList<>();
        for (Object[] row : listingRepository.countBySellerGroupedByStatus(me.getId())) {
            if (row[0] != ListingStatus.DELETED) {
                byStatus.add(new NamedCount(row[0].toString(), ((Number) row[1]).longValue()));
            }
        }
        return new SellerAnalytics(months, byStatus);
    }

    public List<ListingPerformance> performance(UserPrincipal me) {
        Map<Long, Long> wishes = new HashMap<>();
        for (Object[] row : wishlistItemRepository.countsForSeller(me.getId())) {
            wishes.put((Long) row[0], ((Number) row[1]).longValue());
        }
        Map<Long, Long> orders = new HashMap<>();
        for (Object[] row : orderRepository.orderCountsByListing(me.getId(), OrderStatus.CANCELLED)) {
            orders.put((Long) row[0], ((Number) row[1]).longValue());
        }
        List<Listing> listings = listingRepository.findBySellerIdAndStatusNotOrderByCreatedAtDesc(me.getId(), ListingStatus.DELETED);
        return listings.stream()
                .map(l -> new ListingPerformance(l.getId(), l.getTitle(), l.primaryImageUrl(), l.getStatus(),
                        l.getViewCount(), wishes.getOrDefault(l.getId(), 0L), orders.getOrDefault(l.getId(), 0L),
                        l.getPrice()))
                .toList();
    }

    public List<HistoryEntry> history(UserPrincipal me) {
        return historyRepository.findForSeller(me.getId(), PageRequest.of(0, 100)).stream()
                .map(h -> new HistoryEntry(h.getId(), h.getListing().getId(), h.getListing().getTitle(),
                        h.getChangeType().name(), h.getChangedBy().getFullName(), h.getOldValues(), h.getNewValues(),
                        h.getCreatedAt()))
                .toList();
    }

    static BigDecimal orElseZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    static String label(YearMonth ym) {
        return ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + String.valueOf(ym.getYear()).substring(2);
    }
}
