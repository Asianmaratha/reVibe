package com.revibe.insight;

import com.revibe.dto.ListingDtos.PriceInsight;
import com.revibe.entity.Listing;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RuleBasedRiskChecker implements ListingRiskChecker {

    private static final List<String> SUSPICIOUS_PHRASES = List.of(
            "advance payment", "pay in advance", "western union", "gift card", "pay first", "token amount",
            "only whatsapp", "outside the app", "no inspection");

    private final PriceEstimator priceEstimator;

    public RuleBasedRiskChecker(PriceEstimator priceEstimator) {
        this.priceEstimator = priceEstimator;
    }

    @Override
    public List<String> check(Listing l, long openReports) {
        List<String> flags = new ArrayList<>();
        PriceInsight insight = priceEstimator.estimate(l);
        if (insight.averagePrice() != null
                && l.getPrice().compareTo(insight.averagePrice().multiply(new BigDecimal("0.40"))) < 0) {
            flags.add("Price is less than 40% of similar listings");
        }
        if (l.getDescription().trim().length() < 40) {
            flags.add("Very short description");
        }
        String text = (l.getTitle() + " " + l.getDescription()).toLowerCase();
        for (String phrase : SUSPICIOUS_PHRASES) {
            if (text.contains(phrase)) {
                flags.add("Mentions \"" + phrase + "\"");
                break;
            }
        }
        if (openReports >= 2) {
            flags.add("Reported by " + openReports + " users");
        }
        return flags;
    }
}
