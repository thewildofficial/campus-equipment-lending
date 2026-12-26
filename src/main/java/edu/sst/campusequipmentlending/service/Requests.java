package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.function.Function;

final class Requests {
    private Requests() {
    }

    static void checkId(Long id) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException("ID must be positive");
        }
    }

    static <T> Page<T> page(int page, int size, Function<Pageable, Page<T>> query) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidRequestException("Page must be nonnegative and size must be between 1 and 100");
        }
        PageRequest requested = PageRequest.of(page, size, Sort.by("id"));
        // JPA takes an int offset. For larger offsets, get the filtered total with a one-row query.
        if (requested.getOffset() > Integer.MAX_VALUE) {
            long total = query.apply(PageRequest.of(0, 1, requested.getSort())).getTotalElements();
            if (requested.getOffset() < total) {
                throw new InvalidRequestException("Page offset exceeds the supported database range");
            }
            return new PageImpl<>(List.of(), requested, total);
        }
        return query.apply(requested);
    }
}
