package com.revibe.service;

import com.revibe.dto.ListingDtos.ListingSummary;
import com.revibe.entity.Listing;
import com.revibe.entity.Wishlist;
import com.revibe.entity.WishlistItem;
import com.revibe.enums.ListingStatus;
import com.revibe.exception.ConflictException;
import com.revibe.exception.ResourceNotFoundException;
import com.revibe.mapper.ListingMapper;
import com.revibe.repository.ListingRepository;
import com.revibe.repository.UserRepository;
import com.revibe.repository.WishlistItemRepository;
import com.revibe.repository.WishlistRepository;
import com.revibe.security.UserPrincipal;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WishlistService {

    private static final Set<ListingStatus> SAVABLE =
            Set.of(ListingStatus.ACTIVE, ListingStatus.RESERVED, ListingStatus.SOLD);

    private final WishlistRepository wishlistRepository;
    private final WishlistItemRepository itemRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final ListingMapper mapper;

    public WishlistService(WishlistRepository wishlistRepository, WishlistItemRepository itemRepository,
                           ListingRepository listingRepository, UserRepository userRepository, ListingMapper mapper) {
        this.wishlistRepository = wishlistRepository;
        this.itemRepository = itemRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    public List<ListingSummary> list(UserPrincipal me) {
        List<Listing> listings = itemRepository.findAllForUser(me.getId()).stream()
                .map(WishlistItem::getListing)
                .filter(l -> SAVABLE.contains(l.getStatus()))
                .toList();
        return mapper.toSummaries(listings);
    }

    public List<Long> ids(UserPrincipal me) {
        return itemRepository.findListingIdsForUser(me.getId());
    }

    @Transactional
    public void add(Long listingId, UserPrincipal me) {
        Listing listing = listingRepository.findById(listingId)
                .filter(l -> SAVABLE.contains(l.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
        if (itemRepository.existsForUser(me.getId(), listingId)) {
            throw new ConflictException("This item is already in your wishlist.");
        }
        Wishlist wishlist = wishlistRepository.findByUserId(me.getId()).orElseGet(() -> {
            Wishlist w = new Wishlist();
            w.setUser(userRepository.getReferenceById(me.getId()));
            return wishlistRepository.save(w);
        });
        WishlistItem item = new WishlistItem();
        item.setWishlist(wishlist);
        item.setListing(listing);
        itemRepository.save(item);
    }

    @Transactional
    public void remove(Long listingId, UserPrincipal me) {
        int removed = itemRepository.deleteForUser(me.getId(), listingId);
        if (removed == 0) {
            throw new ResourceNotFoundException("This item is not in your wishlist.");
        }
    }
}
