package com.revibe.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.revibe.entity.Listing;
import com.revibe.entity.ListingHistory;
import com.revibe.entity.User;
import com.revibe.enums.ChangeType;
import com.revibe.repository.ListingHistoryRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Writes the listing_history rows. Every change to a listing leaves a trace here. */
@Service
public class HistoryService {

    private final ListingHistoryRepository historyRepository;
    private final ObjectMapper objectMapper;

    public HistoryService(ListingHistoryRepository historyRepository, ObjectMapper objectMapper) {
        this.historyRepository = historyRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(Listing listing, User changedBy, ChangeType type, Map<String, Object> oldValues,
                       Map<String, Object> newValues) {
        ListingHistory h = new ListingHistory();
        h.setListing(listing);
        h.setChangedBy(changedBy);
        h.setChangeType(type);
        h.setOldValues(toJson(oldValues));
        h.setNewValues(toJson(newValues));
        historyRepository.save(h);
    }

    /** Keeps long text short so the snapshot always fits in the column. */
    public static Object shorten(Object value) {
        if (value instanceof String s && s.length() > 120) {
            return s.substring(0, 120) + "...";
        }
        return value;
    }

    public static Map<String, Object> map(Object... keyValues) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            m.put((String) keyValues[i], shorten(keyValues[i + 1]));
        }
        return m;
    }

    private String toJson(Map<String, Object> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(values);
            return json.length() > 1990 ? json.substring(0, 1990) : json;
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
