package com.revibe.enums;

/**
 * ACTIVE   - visible and can be bought
 * RESERVED - a buyer placed an order that is not finished yet
 * SOLD     - sold (order delivered, or seller marked it sold)
 * INACTIVE - seller paused the listing
 * REMOVED  - removed by an admin (moderation)
 * DELETED  - deleted by the seller (soft delete, so orders and history stay intact)
 */
public enum ListingStatus {
    ACTIVE,
    RESERVED,
    SOLD,
    INACTIVE,
    REMOVED,
    DELETED
}
