package com.revibe.insight;

import com.revibe.entity.Listing;
import java.util.List;

/**
 * Extension point for "suspicious listing detection". The current implementation is a short list of
 * readable rules (RuleBasedRiskChecker). It is clearly NOT an AI model. A trained model can implement
 * this same interface later.
 */
public interface ListingRiskChecker {

    List<String> check(Listing listing, long openReports);
}
