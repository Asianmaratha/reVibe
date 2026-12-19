package com.revibe.service;

import com.revibe.dto.CommonDtos.PageResponse;
import com.revibe.dto.ListingDtos.HistoryEntry;
import com.revibe.dto.ListingDtos.ListingDetail;
import com.revibe.dto.ListingDtos.ListingRequest;
import com.revibe.dto.ListingDtos.ListingSummary;
import com.revibe.dto.ListingDtos.PriceInsight;
import com.revibe.dto.ListingDtos.ReportRequest;
import com.revibe.entity.Category;
import com.revibe.entity.Listing;
import com.revibe.entity.ListingReport;
import com.revibe.entity.User;
import com.revibe.enums.ChangeType;
import com.revibe.enums.ItemCondition;
import com.revibe.enums.ListingStatus;
import com.revibe.enums.OrderStatus;
import com.revibe.exception.BadRequestException;
import com.revibe.exception.ConflictException;
import com.revibe.exception.ForbiddenException;
import com.revibe.exception.ResourceNotFoundException;
import com.revibe.insight.PriceEstimator;
import com.revibe.insight.RecommendationProvider;
import com.revibe.mapper.ListingMapper;
import com.revibe.repository.CategoryRepository;
import com.revibe.repository.ListingHistoryRepository;
import com.revibe.repository.ListingReportRepository;
import com.revibe.repository.ListingRepository;
import com.revibe.repository.OrderRepository;
import com.revibe.repository.UserRepository;
import com.revibe.repository.WishlistItemRepository;
import com.revibe.security.UserPrincipal;
import com.revibe.specification.ListingSpecification;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ListingService {

    private static final Set<ListingStatus> PUBLIC_STATUSES =
            Set.of(ListingStatus.ACTIVE, ListingStatus.RESERVED, ListingStatus.SOLD);
    private static final Set<ListingStatus> SELLER_SETTABLE =
            Set.of(ListingStatus.ACTIVE, ListingStatus.INACTIVE, ListingStatus.SOLD);

    private final ListingRepository listingRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final ListingHistoryRepository historyRepository;
    private final ListingReportRepository reportRepository;
    private final HistoryService historyService;
    private final ListingMapper mapper;
    private final PriceEstimator priceEstimator;
    private final RecommendationProvider recommendationProvider;

    public ListingService(ListingRepository listingRepository, CategoryRepository categoryRepository,
                          UserRepository userRepository, OrderRepository orderRepository,
                          WishlistItemRepository wishlistItemRepository, ListingHistoryRepository historyRepository,
                          ListingReportRepository reportRepository, HistoryService historyService,
                          ListingMapper mapper, PriceEstimator priceEstimator,
                          RecommendationProvider recommendationProvider) {
        this.listingRepository = listingRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.historyRepository = historyRepository;
        this.reportRepository = reportRepository;
        this.historyService = historyService;
        this.mapper = mapper;
        this.priceEstimator = priceEstimator;
        this.recommendationProvider = recommendationProvider;
    }

    // ------------------------------------------------------------------ browsing (public)

    public PageResponse<ListingSummary> search(String q, String category, BigDecimal minPrice, BigDecimal maxPrice,
                                               ItemCondition condition, String location, Long sellerId,
                                               String sort, int page, int size) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("Minimum price cannot be greater than maximum price.");
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 48), sortFor(sort));
        Page<Listing> result = listingRepository.findAll(
                ListingSpecification.publicSearch(q, category, minPrice, maxPrice, condition, location, sellerId), pageable);
        List<ListingSummary> content = mapper.toSummaries(result.getContent());
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages());
    }

    private Sort sortFor(String sort) {
        String s = sort == null ? "newest" : sort;
        Sort.Order tieBreaker = Sort.Order.desc("id");
        return switch (s) {
            case "price_asc" -> Sort.by(Sort.Order.asc("price"), tieBreaker);
            case "price_desc" -> Sort.by(Sort.Order.desc("price"), tieBreaker);
            case "popular" -> Sort.by(Sort.Order.desc("viewCount"), Sort.Order.desc("createdAt"), tieBreaker);
            default -> Sort.by(Sort.Order.desc("createdAt"), tieBreaker);
        };
    }

    public List<ListingSummary> featured() {
        return mapper.toSummaries(listingRepository.findByStatusOrderByViewCountDesc(ListingStatus.ACTIVE, PageRequest.of(0, 8)));
    }

    public List<ListingSummary> recent() {
        return mapper.toSummaries(listingRepository.findByStatusOrderByCreatedAtDesc(ListingStatus.ACTIVE, PageRequest.of(0, 8)));
    }

    public List<ListingSummary> trendingDeals() {
        return mapper.toSummaries(listingRepository.findBestDeals(ListingStatus.ACTIVE, PageRequest.of(0, 8)));
    }

    /** Opens a product page. Counts one view when the visitor is not the seller. Not read-only because of that. */
    @Transactional
    public ListingDetail getDetail(Long id, UserPrincipal viewer) {
        Listing l = findVisible(id, viewer);
        boolean isOwner = viewer != null && viewer.getId().equals(l.getSeller().getId());
        if (!isOwner && l.getStatus() == ListingStatus.ACTIVE) {
            listingRepository.incrementViews(id);
        }
        boolean wishlisted = viewer != null && wishlistItemRepository.existsForUser(viewer.getId(), id);
        return mapper.toDetail(l, viewer == null ? null : viewer.getId(), viewer != null, wishlisted,
                wishlistItemRepository.countByListingId(id));
    }

    public List<ListingSummary> similar(Long id, UserPrincipal viewer) {
        Listing l = findVisible(id, viewer);
        return mapper.toSummaries(recommendationProvider.similarTo(l, 4));
    }

    public PriceInsight priceInsight(Long id, UserPrincipal viewer) {
        return priceEstimator.estimate(findVisible(id, viewer));
    }

    // ------------------------------------------------------------------ seller actions

    @Transactional
    public ListingDetail create(ListingRequest req, UserPrincipal me) {
        validatePrices(req);
        validateImageUrls(req.imageUrls());
        User seller = userRepository.getReferenceById(me.getId());
        Listing l = new Listing();
        l.setSeller(seller);
        applyRequest(l, req);
        l.setStatus(ListingStatus.ACTIVE);
        l.replaceImages(req.imageUrls());
        listingRepository.save(l);
        historyService.record(l, seller, ChangeType.CREATED, null,
                HistoryService.map("title", l.getTitle(), "price", l.getPrice(), "status", l.getStatus().name()));
        return mapper.toDetail(l, me.getId(), true, false, 0);
    }

    @Transactional
    public ListingDetail update(Long id, ListingRequest req, UserPrincipal me) {
        validatePrices(req);
        validateImageUrls(req.imageUrls());
        Listing l = getOwned(id, me);
        if (l.getStatus() != ListingStatus.ACTIVE && l.getStatus() != ListingStatus.INACTIVE) {
            throw new ConflictException("This listing can no longer be edited (status: " + l.getStatus() + ").");
        }
        Map<String, Object> before = HistoryService.map("title", l.getTitle(), "description", l.getDescription(),
                "price", l.getPrice(), "originalPrice", l.getOriginalPrice(), "condition", l.getItemCondition().name(),
                "location", l.getLocation(), "category", l.getCategory().getName());
        applyRequest(l, req);
        l.replaceImages(req.imageUrls());
        Map<String, Object> after = HistoryService.map("title", l.getTitle(), "description", l.getDescription(),
                "price", l.getPrice(), "originalPrice", l.getOriginalPrice(), "condition", l.getItemCondition().name(),
                "location", l.getLocation(), "category", l.getCategory().getName());
        historyService.record(l, userRepository.getReferenceById(me.getId()), ChangeType.UPDATED, before, after);
        listingRepository.flush();
        boolean wishlisted = wishlistItemRepository.existsForUser(me.getId(), id);
        return mapper.toDetail(l, me.getId(), true, wishlisted, wishlistItemRepository.countByListingId(id));
    }

    @Transactional
    public ListingDetail changeStatus(Long id, ListingStatus target, UserPrincipal me) {
        Listing l = getOwned(id, me);
        if (!SELLER_SETTABLE.contains(target)) {
            throw new BadRequestException("You can set a listing to ACTIVE, INACTIVE or SOLD.");
        }
        ListingStatus current = l.getStatus();
        if (current == ListingStatus.REMOVED) {
            throw new ForbiddenException("This listing was removed by a moderator.");
        }
        if (current == ListingStatus.RESERVED) {
            throw new ConflictException("This listing has an open order. Finish or cancel the order first.");
        }
        if (current == ListingStatus.SOLD && orderRepository.existsByListingIdAndStatusIn(id, List.of(OrderStatus.DELIVERED))) {
            throw new ConflictException("This item was delivered to a buyer, so it cannot be changed.");
        }
        if (current != target) {
            l.setStatus(target);
            historyService.record(l, userRepository.getReferenceById(me.getId()), ChangeType.STATUS_CHANGED,
                    HistoryService.map("status", current.name()), HistoryService.map("status", target.name()));
        }
        boolean wishlisted = wishlistItemRepository.existsForUser(me.getId(), id);
        return mapper.toDetail(l, me.getId(), true, wishlisted, wishlistItemRepository.countByListingId(id));
    }

    /** Soft delete: the row stays so old orders and history remain valid. */
    @Transactional
    public void delete(Long id, UserPrincipal me) {
        Listing l = getOwned(id, me);
        if (l.getStatus() == ListingStatus.RESERVED) {
            throw new ConflictException("This listing has an open order. Finish or cancel the order first.");
        }
        ListingStatus old = l.getStatus();
        l.setStatus(ListingStatus.DELETED);
        wishlistItemRepository.deleteByListing(id);
        historyService.record(l, userRepository.getReferenceById(me.getId()), ChangeType.STATUS_CHANGED,
                HistoryService.map("status", old.name()), HistoryService.map("status", ListingStatus.DELETED.name()));
    }

    /** All of the seller's own listings (every status except deleted), newest first. */
    public List<ListingSummary> mine(ListingStatus statusFilter, UserPrincipal me) {
        List<Listing> all = listingRepository.findBySellerIdAndStatusNotOrderByCreatedAtDesc(me.getId(), ListingStatus.DELETED);
        if (statusFilter != null) {
            all = all.stream().filter(l -> l.getStatus() == statusFilter).toList();
        }
        return mapper.toSummaries(all);
    }

    public List<HistoryEntry> history(Long id, UserPrincipal me) {
        Listing l = listingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
        if (!me.isAdmin() && !me.getId().equals(l.getSeller().getId())) {
            throw new ForbiddenException("Only the seller can see the history of a listing.");
        }
        return historyRepository.findByListingIdOrderByCreatedAtDesc(id).stream()
                .map(h -> new HistoryEntry(h.getId(), l.getId(), l.getTitle(), h.getChangeType().name(),
                        h.getChangedBy().getFullName(), h.getOldValues(), h.getNewValues(), h.getCreatedAt()))
                .toList();
    }

    // ------------------------------------------------------------------ reporting

    @Transactional
    public void report(Long id, ReportRequest req, UserPrincipal me) {
        Listing l = findVisible(id, me);
        if (l.getSeller().getId().equals(me.getId())) {
            throw new BadRequestException("You cannot report your own listing.");
        }
        if (reportRepository.existsByListingIdAndReporterId(id, me.getId())) {
            throw new ConflictException("You have already reported this listing.");
        }
        ListingReport r = new ListingReport();
        r.setListing(l);
        r.setReporter(userRepository.getReferenceById(me.getId()));
        r.setReason(req.reason().trim());
        r.setDetails(req.details() == null || req.details().isBlank() ? null : req.details().trim());
        reportRepository.save(r);
    }

    // ------------------------------------------------------------------ helpers

    /** A listing the viewer is allowed to see. Hidden listings look like they do not exist (404). */
    private Listing findVisible(Long id, UserPrincipal viewer) {
        Listing l = listingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
        boolean visible = PUBLIC_STATUSES.contains(l.getStatus());
        boolean privileged = viewer != null && l.getStatus() != ListingStatus.DELETED
                && (viewer.isAdmin() || viewer.getId().equals(l.getSeller().getId()));
        if (!visible && !privileged) {
            throw new ResourceNotFoundException("Listing not found.");
        }
        return l;
    }

    /** Ownership check: only the seller of a listing may change it. The id comes from the security context. */
    private Listing getOwned(Long id, UserPrincipal me) {
        Listing l = listingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
        if (l.getStatus() == ListingStatus.DELETED) {
            throw new ResourceNotFoundException("Listing not found.");
        }
        if (!l.getSeller().getId().equals(me.getId())) {
            throw new ForbiddenException("You can only change your own listings.");
        }
        return l;
    }

    private void applyRequest(Listing l, ListingRequest req) {
        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new BadRequestException("Selected category does not exist."));
        l.setCategory(category);
        l.setTitle(req.title().trim());
        l.setDescription(req.description().trim());
        l.setPrice(req.price());
        l.setOriginalPrice(req.originalPrice());
        l.setItemCondition(req.condition());
        l.setLocation(req.location().trim());
    }

    private void validatePrices(ListingRequest req) {
        if (req.originalPrice() != null && req.originalPrice().compareTo(req.price()) < 0) {
            throw new BadRequestException("Original price cannot be lower than the selling price.");
        }
    }

    /** Images must be files we stored ourselves (from /api/listings/images) or an https image link. */
    private void validateImageUrls(List<String> urls) {
        for (String u : urls) {
            boolean ours = u.startsWith("/uploads/") && !u.contains("..");
            boolean external = u.startsWith("https://") && u.length() <= 500;
            if (!ours && !external) {
                throw new BadRequestException("Invalid image link.");
            }
        }
    }
}
