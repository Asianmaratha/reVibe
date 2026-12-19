package com.revibe.insight;

import com.revibe.entity.Listing;
import java.util.List;

/** Extension point for "similar product recommendations". */
public interface RecommendationProvider {

    List<Listing> similarTo(Listing listing, int limit);
}
