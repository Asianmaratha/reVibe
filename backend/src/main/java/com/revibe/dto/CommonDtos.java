package com.revibe.dto;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Small DTOs shared by many endpoints. */
public final class CommonDtos {

    private CommonDtos() {
    }

    public record MessageResponse(String message) {
    }

    /** Our own page wrapper, so the JSON shape stays stable and simple for React. */
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

        public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
            return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                    page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }

    public record NamedCount(String name, long count) {
    }

    public record MonthPoint(String month, long orders, java.math.BigDecimal revenue) {
    }
}
