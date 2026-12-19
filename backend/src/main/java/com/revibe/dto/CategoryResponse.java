package com.revibe.dto;

public record CategoryResponse(Long id, String name, String slug, String icon, String description, long listingCount) {
}
