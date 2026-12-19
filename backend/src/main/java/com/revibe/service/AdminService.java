package com.revibe.service;

import com.revibe.dto.AdminDtos.AdminAnalytics;
import com.revibe.dto.AdminDtos.AdminListingResponse;
import com.revibe.dto.AdminDtos.AdminOverview;
import com.revibe.dto.AdminDtos.AdminUserResponse;
import com.revibe.dto.AdminDtos.ContactMessageResponse;
import com.revibe.dto.AdminDtos.ReportResponse;
import com.revibe.dto.AdminDtos.ResolveReportRequest;
import com.revibe.dto.CommonDtos.MonthPoint;
import com.revibe.dto.CommonDtos.NamedCount;
import com.revibe.dto.CommonDtos.PageResponse;
import com.revibe.dto.OrderDtos.OrderResponse;
import com.revibe.dto.ReviewDtos.ReviewResponse;
import com.revibe.entity.Listing;
import com.revibe.entity.ListingReport;
import com.revibe.entity.User;
import com.revibe.enums.ChangeType;
import com.revibe.enums.ListingStatus;
import com.revibe.enums.OrderStatus;
import com.revibe.enums.ReportStatus;
import com.revibe.enums.Role;
import com.revibe.exception.BadRequestException;
import com.revibe.exception.ConflictException;
import com.revibe.exception.ResourceNotFoundException;
import com.revibe.insight.ListingRiskChecker;
import com.revibe.mapper.OrderMapper;
import com.revibe.mapper.ReviewMapper;
import com.revibe.mapper.UserMapper;
import com.revibe.repository.ContactMessageRepository;
import com.revibe.repository.ListingReportRepository;
import com.revibe.repository.ListingRepository;
import com.revibe.repository.OrderRepository;
import com.revibe.repository.ReviewRepository;
import com.revibe.repository.UserRepository;
import com.revibe.security.UserPrincipal;
import com.revibe.specification.ListingSpecification;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private static final Set<ListingStatus> MODERATION_TARGETS =
            EnumSet.of(ListingStatus.ACTIVE, ListingStatus.INACTIVE, ListingStatus.REMOVED);

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final ListingReportRepository reportRepository;
    private final ContactMessageRepository contactRepository;
    private final HistoryService historyService;
    private final ListingRiskChecker riskChecker;
    private final OrderMapper orderMapper;
    private final NotificationService notifications;

    public AdminService(UserRepository userRepository, ListingRepository listingRepository,
                        OrderRepository orderRepository, ReviewRepository reviewRepository,
                        ListingReportRepository reportRepository, ContactMessageRepository contactRepository,
                        HistoryService historyService, ListingRiskChecker riskChecker, OrderMapper orderMapper,
                        NotificationService notifications) {
        this.userRepository = userRepository;
        this.listingRepository = listingRepository;
        this.orderRepository = orderRepository;
        this.reviewRepository = reviewRepository;
        this.reportRepository = reportRepository;
        this.contactRepository = contactRepository;
        this.historyService = historyService;
        this.riskChecker = riskChecker;
        this.orderMapper = orderMapper;
        this.notifications = notifications;
    }

    public AdminOverview overview() {
        long listings = listingRepository.count() - listingRepository.countByStatus(ListingStatus.DELETED);
        return new AdminOverview(userRepository.count(), listings,
                listingRepository.countByStatus(ListingStatus.ACTIVE), orderRepository.count(),
                reportRepository.countByStatus(ReportStatus.OPEN),
                SellerService.orElseZero(orderRepository.sumByStatus(OrderStatus.DELIVERED)));
    }

    // ---------------------------------------------------------------- users

    public PageResponse<AdminUserResponse> users(String q, int page, int size) {
        Page<User> result = userRepository.search(blank(q), pageable(page, size, Sort.by(Sort.Order.desc("createdAt"))));
        return PageResponse.from(result, u -> new AdminUserResponse(u.getId(), u.getFullName(), u.getEmail(),
                u.getRole(), u.getCity(), u.isEnabled(), u.getCreatedAt()));
    }

    @Transactional
    public AdminUserResponse setUserEnabled(Long userId, boolean enabled, UserPrincipal admin) {
        User u = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (u.getId().equals(admin.getId())) {
            throw new BadRequestException("You cannot disable your own account.");
        }
        if (u.getRole() == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be disabled from here.");
        }
        u.setEnabled(enabled);
        return new AdminUserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.getCity(),
                u.isEnabled(), u.getCreatedAt());
    }

    // ---------------------------------------------------------------- listings

    public PageResponse<AdminListingResponse> listings(String q, ListingStatus status, int page, int size) {
        Page<Listing> result = listingRepository.findAll(ListingSpecification.adminSearch(blank(q), status),
                pageable(page, size, Sort.by(Sort.Order.desc("createdAt"))));
        Map<Long, Long> openReports = new HashMap<>();
        List<Long> ids = result.getContent().stream().map(Listing::getId).toList();
        if (!ids.isEmpty()) {
            for (Object[] row : reportRepository.openCounts(ids, ReportStatus.OPEN)) {
                openReports.put((Long) row[0], ((Number) row[1]).longValue());
            }
        }
        return PageResponse.from(result, l -> {
            long open = openReports.getOrDefault(l.getId(), 0L);
            return new AdminListingResponse(l.getId(), l.getTitle(), l.getPrice(), l.getCategory().getName(),
                    l.getStatus(), l.getSeller().getId(), l.getSeller().getFullName(), l.primaryImageUrl(), open,
                    riskChecker.check(l, open), l.getCreatedAt());
        });
    }

    @Transactional
    public void moderateListing(Long id, ListingStatus target, UserPrincipal admin) {
        if (!MODERATION_TARGETS.contains(target)) {
            throw new BadRequestException("Admins can set a listing to ACTIVE, INACTIVE or REMOVED.");
        }
        Listing l = listingRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
        applyModeration(l, target, admin);
    }

    private void applyModeration(Listing l, ListingStatus target, UserPrincipal admin) {
        ListingStatus current = l.getStatus();
        if (current == ListingStatus.DELETED) {
            throw new ConflictException("This listing was deleted by its seller.");
        }
        if (current == ListingStatus.RESERVED || current == ListingStatus.SOLD) {
            if (target == ListingStatus.ACTIVE) {
                throw new ConflictException("A reserved or sold listing cannot be re-activated.");
            }
        }
        if (current != target) {
            l.setStatus(target);
            historyService.record(l, userRepository.getReferenceById(admin.getId()), ChangeType.MODERATED,
                    HistoryService.map("status", current.name()), HistoryService.map("status", target.name()));
            if (target == ListingStatus.REMOVED) {
                notifications.send(l.getSeller().getId(), com.revibe.enums.NotificationType.LISTING_REMOVED,
                        "Listing removed",
                        "Your listing \"" + l.getTitle() + "\" was removed by a moderator for breaking the rules.",
                        "/my-listings");
            }
        }
    }

    // ---------------------------------------------------------------- orders & reviews

    public PageResponse<OrderResponse> orders(int page, int size, UserPrincipal admin) {
        var result = orderRepository.findAllPaged(pageable(page, size, Sort.by(Sort.Order.desc("createdAt"))));
        List<OrderResponse> content = orderMapper.toResponses(result.getContent(), admin.getId());
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages());
    }

    public PageResponse<ReviewResponse> reviews(int page, int size) {
        var result = reviewRepository.findAllPaged(pageable(page, size, Sort.by(Sort.Order.desc("createdAt"))));
        return PageResponse.from(result, ReviewMapper::toResponse);
    }

    @Transactional
    public void deleteReview(Long id) {
        if (!reviewRepository.existsById(id)) {
            throw new ResourceNotFoundException("Review not found.");
        }
        reviewRepository.deleteById(id);
    }

    // ---------------------------------------------------------------- reports

    public PageResponse<ReportResponse> reports(ReportStatus status, int page, int size) {
        var result = reportRepository.findByOptionalStatus(status, pageable(page, size, Sort.by(Sort.Order.desc("createdAt"))));
        return PageResponse.from(result, r -> toReport(r));
    }

    @Transactional
    public ReportResponse resolveReport(Long id, ResolveReportRequest req, UserPrincipal admin) {
        ListingReport r = reportRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Report not found."));
        r.setStatus(req.status());
        if (req.removeListing()) {
            Listing l = listingRepository.findByIdForUpdate(r.getListing().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
            applyModeration(l, ListingStatus.REMOVED, admin);
        }
        return toReport(r);
    }

    private ReportResponse toReport(ListingReport r) {
        return new ReportResponse(r.getId(), r.getListing().getId(), r.getListing().getTitle(),
                r.getListing().getStatus(), r.getReporter().getId(), r.getReporter().getFullName(), r.getReason(),
                r.getDetails(), r.getStatus(), r.getCreatedAt());
    }

    // ---------------------------------------------------------------- messages & analytics

    public List<ContactMessageResponse> messages() {
        return contactRepository.findAll(Sort.by(Sort.Order.desc("createdAt"))).stream()
                .map(m -> new ContactMessageResponse(m.getId(), m.getName(), m.getEmail(), m.getMessage(), m.getCreatedAt()))
                .toList();
    }

    public AdminAnalytics analytics() {
        YearMonth start = YearMonth.now().minusMonths(5);
        LocalDateTime from = start.atDay(1).atStartOfDay();

        Map<YearMonth, Object[]> orders = new HashMap<>();
        for (Object[] row : orderRepository.monthlyAll(SellerService.COUNTED, from)) {
            orders.put(YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue()), row);
        }
        Map<YearMonth, Long> signups = new HashMap<>();
        for (Object[] row : userRepository.signupsByMonth(from)) {
            signups.put(YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue()), ((Number) row[2]).longValue());
        }
        List<MonthPoint> orderPoints = new ArrayList<>();
        List<NamedCount> signupPoints = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            YearMonth ym = start.plusMonths(i);
            Object[] o = orders.get(ym);
            orderPoints.add(new MonthPoint(SellerService.label(ym), o == null ? 0 : ((Number) o[2]).longValue(),
                    o == null ? BigDecimal.ZERO : new BigDecimal(o[3].toString())));
            signupPoints.add(new NamedCount(SellerService.label(ym), signups.getOrDefault(ym, 0L)));
        }
        List<NamedCount> byCategory = new ArrayList<>();
        for (Object[] row : listingRepository.countByCategoryName(
                List.of(ListingStatus.ACTIVE, ListingStatus.RESERVED, ListingStatus.SOLD))) {
            byCategory.add(new NamedCount((String) row[0], ((Number) row[1]).longValue()));
        }
        List<NamedCount> byStatus = new ArrayList<>();
        for (Object[] row : orderRepository.countGroupedByStatus()) {
            byStatus.add(new NamedCount(row[0].toString(), ((Number) row[1]).longValue()));
        }
        return new AdminAnalytics(orderPoints, signupPoints, byCategory, byStatus);
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static PageRequest pageable(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort);
    }
}
