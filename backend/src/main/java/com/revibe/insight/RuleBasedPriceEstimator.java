package com.revibe.insight;

import com.revibe.dto.ListingDtos.PriceInsight;
import com.revibe.entity.Listing;
import com.revibe.enums.ListingStatus;
import com.revibe.repository.ListingRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

/** Compares the price with the average of other listings in the same category and condition. Not AI. */
@Component
public class RuleBasedPriceEstimator implements PriceEstimator {

    private static final int MIN_SAMPLES = 3;
    private final ListingRepository listingRepository;

    public RuleBasedPriceEstimator(ListingRepository listingRepository) {
        this.listingRepository = listingRepository;
    }

    @Override
    public PriceInsight estimate(Listing l) {
        List<Object[]> rows = listingRepository.priceStats(l.getCategory().getId(), l.getItemCondition(),
                List.of(ListingStatus.ACTIVE, ListingStatus.RESERVED, ListingStatus.SOLD), l.getId());
        Object[] row = rows.isEmpty() ? null : rows.get(0);
        long count = row == null || row[3] == null ? 0 : ((Number) row[3]).longValue();
        String note = "Rule-based comparison with similar listings. AI-powered price estimation is planned for a future version.";
        if (count < MIN_SAMPLES) {
            return new PriceInsight("RULE_BASED_AVERAGE", null, null, null, count, "NOT_ENOUGH_DATA",
                    "Not enough similar listings yet to compare. " + note);
        }
        BigDecimal avg = BigDecimal.valueOf(((Number) row[0]).doubleValue()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal min = new BigDecimal(row[1].toString()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal max = new BigDecimal(row[2].toString()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal ratio = l.getPrice().divide(avg, 4, RoundingMode.HALF_UP);
        String verdict;
        if (ratio.compareTo(new BigDecimal("0.85")) <= 0) {
            verdict = "BELOW_AVERAGE";
        } else if (ratio.compareTo(new BigDecimal("1.20")) >= 0) {
            verdict = "ABOVE_AVERAGE";
        } else {
            verdict = "FAIR";
        }
        return new PriceInsight("RULE_BASED_AVERAGE", avg, min, max, count, verdict, note);
    }
}
