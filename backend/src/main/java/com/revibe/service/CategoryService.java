package com.revibe.service;

import com.revibe.dto.CategoryResponse;
import com.revibe.enums.ListingStatus;
import com.revibe.repository.CategoryRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryResponse> findAll() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : categoryRepository.countListingsByCategory(ListingStatus.ACTIVE)) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return categoryRepository.findAll().stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName(), c.getSlug(), c.getIcon(), c.getDescription(),
                        counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }
}
