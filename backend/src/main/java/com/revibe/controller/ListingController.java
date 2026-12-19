package com.revibe.controller;

import com.revibe.dto.CommonDtos.MessageResponse;
import com.revibe.dto.CommonDtos.PageResponse;
import com.revibe.dto.ListingDtos.HistoryEntry;
import com.revibe.dto.ListingDtos.ImageUploadResponse;
import com.revibe.dto.ListingDtos.ListingDetail;
import com.revibe.dto.ListingDtos.ListingRequest;
import com.revibe.dto.ListingDtos.ListingSummary;
import com.revibe.dto.ListingDtos.PriceInsight;
import com.revibe.dto.ListingDtos.ReportRequest;
import com.revibe.dto.ListingDtos.StatusRequest;
import com.revibe.enums.ItemCondition;
import com.revibe.enums.ListingStatus;
import com.revibe.security.UserPrincipal;
import com.revibe.service.ImageStorageService;
import com.revibe.service.ListingService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/listings")
public class ListingController {

    private final ListingService listingService;
    private final ImageStorageService imageStorageService;

    public ListingController(ListingService listingService, ImageStorageService imageStorageService) {
        this.listingService = listingService;
        this.imageStorageService = imageStorageService;
    }

    // ------------------------------------------------------------- public

    @GetMapping
    public PageResponse<ListingSummary> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) ItemCondition condition,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Long sellerId,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return listingService.search(q, category, minPrice, maxPrice, condition, location, sellerId, sort, page, size);
    }

    @GetMapping("/featured")
    public List<ListingSummary> featured() {
        return listingService.featured();
    }

    @GetMapping("/recent")
    public List<ListingSummary> recent() {
        return listingService.recent();
    }

    @GetMapping("/trending")
    public List<ListingSummary> trending() {
        return listingService.trendingDeals();
    }

    @GetMapping("/{id}")
    public ListingDetail detail(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        return listingService.getDetail(id, me);
    }

    @GetMapping("/{id}/similar")
    public List<ListingSummary> similar(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        return listingService.similar(id, me);
    }

    @GetMapping("/{id}/price-insight")
    public PriceInsight priceInsight(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        return listingService.priceInsight(id, me);
    }

    // ------------------------------------------------------------- logged-in

    @GetMapping("/mine")
    public List<ListingSummary> mine(@RequestParam(required = false) ListingStatus status,
                                     @AuthenticationPrincipal UserPrincipal me) {
        return listingService.mine(status, me);
    }

    @GetMapping("/{id}/history")
    public List<HistoryEntry> history(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        return listingService.history(id, me);
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImageUploadResponse uploadImages(@RequestPart("files") List<MultipartFile> files) {
        return new ImageUploadResponse(imageStorageService.store(files));
    }

    @PostMapping
    public ResponseEntity<ListingDetail> create(@Valid @RequestBody ListingRequest req,
                                                @AuthenticationPrincipal UserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(listingService.create(req, me));
    }

    @PutMapping("/{id}")
    public ListingDetail update(@PathVariable Long id, @Valid @RequestBody ListingRequest req,
                                @AuthenticationPrincipal UserPrincipal me) {
        return listingService.update(id, req, me);
    }

    @PatchMapping("/{id}/status")
    public ListingDetail changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req,
                                      @AuthenticationPrincipal UserPrincipal me) {
        return listingService.changeStatus(id, req.status(), me);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        listingService.delete(id, me);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/report")
    public ResponseEntity<MessageResponse> report(@PathVariable Long id, @Valid @RequestBody ReportRequest req,
                                                  @AuthenticationPrincipal UserPrincipal me) {
        listingService.report(id, req, me);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Thanks! Our team will review this listing."));
    }
}
