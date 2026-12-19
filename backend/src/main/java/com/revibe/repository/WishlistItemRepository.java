package com.revibe.repository;

import com.revibe.entity.WishlistItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WishlistItemRepository extends JpaRepository<WishlistItem, Long> {

    @Query("select count(i) > 0 from WishlistItem i where i.wishlist.user.id = :userId and i.listing.id = :listingId")
    boolean existsForUser(@Param("userId") Long userId, @Param("listingId") Long listingId);

    @Query("select i from WishlistItem i join fetch i.listing where i.wishlist.user.id = :userId order by i.createdAt desc")
    List<WishlistItem> findAllForUser(@Param("userId") Long userId);

    @Query("select i.listing.id from WishlistItem i where i.wishlist.user.id = :userId")
    List<Long> findListingIdsForUser(@Param("userId") Long userId);

    @Modifying
    @Query("delete from WishlistItem i where i.wishlist.user.id = :userId and i.listing.id = :listingId")
    int deleteForUser(@Param("userId") Long userId, @Param("listingId") Long listingId);

    @Modifying
    @Query("delete from WishlistItem i where i.listing.id = :listingId")
    void deleteByListing(@Param("listingId") Long listingId);

    long countByListingId(Long listingId);

    @Query("select i.listing.id, count(i) from WishlistItem i where i.listing.seller.id = :sellerId group by i.listing.id")
    List<Object[]> countsForSeller(@Param("sellerId") Long sellerId);

    @Query("select count(i) from WishlistItem i where i.wishlist.user.id = :userId")
    long countForUser(@Param("userId") Long userId);
}
