package com.revibe.insight;

import com.revibe.dto.ListingDtos.PriceInsight;
import com.revibe.entity.Listing;

/**
 * Extension point for "fair price estimation". Today it is implemented with a plain average
 * (RuleBasedPriceEstimator). Later a real ML-based implementation can replace it without
 * changing controllers or the frontend.
 */
public interface PriceEstimator {

    PriceInsight estimate(Listing listing);
}
