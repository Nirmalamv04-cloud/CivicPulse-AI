package com.civicpulse.common.util;

import com.civicpulse.common.exception.BadRequestException;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Builds safe {@link Pageable}s: clamps size and only allows sorting by a whitelist of fields. */
public final class PageRequests {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private PageRequests() {
    }

    /**
     * @param allowedSorts public sort key -> entity property
     * @param defaultKey   key used when {@code sortBy} is blank
     */
    public static Pageable of(Integer page, Integer size, String sortBy, String direction,
                              Map<String, String> allowedSorts, String defaultKey) {
        int safePage = page == null ? 0 : Math.max(page, 0);
        int safeSize = size == null ? DEFAULT_SIZE : Math.min(Math.max(size, 1), MAX_SIZE);

        String key = (sortBy == null || sortBy.isBlank()) ? defaultKey : sortBy;
        String property = allowedSorts.get(key);
        if (property == null) {
            throw new BadRequestException("Unsupported sort field '" + key + "'. Allowed: " + allowedSorts.keySet());
        }

        Sort.Direction dir = Sort.Direction.DESC;
        if (direction != null && !direction.isBlank()) {
            if (direction.equalsIgnoreCase("asc")) {
                dir = Sort.Direction.ASC;
            } else if (!direction.equalsIgnoreCase("desc")) {
                throw new BadRequestException("Sort direction must be 'asc' or 'desc'");
            }
        }

        Sort sort = Sort.by(dir, property).and(Sort.by(Sort.Direction.DESC, "id"));
        return PageRequest.of(safePage, safeSize, sort);
    }
}
