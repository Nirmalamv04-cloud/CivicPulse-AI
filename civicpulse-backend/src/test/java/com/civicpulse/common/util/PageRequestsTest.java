package com.civicpulse.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.civicpulse.common.exception.BadRequestException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PageRequestsTest {

    private static final Map<String, String> SORTS = Map.of("createdAt", "createdAt", "priority", "priorityRank");

    @Test
    void usesDefaultsWhenNothingGiven() {
        Pageable p = PageRequests.of(null, null, null, null, SORTS, "createdAt");
        assertThat(p.getPageNumber()).isZero();
        assertThat(p.getPageSize()).isEqualTo(20);
        assertThat(p.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void clampsPageSizeAndNegativePage() {
        Pageable p = PageRequests.of(-5, 100000, null, null, SORTS, "createdAt");
        assertThat(p.getPageNumber()).isZero();
        assertThat(p.getPageSize()).isEqualTo(100);
    }

    @Test
    void mapsPublicSortKeyToEntityProperty() {
        Pageable p = PageRequests.of(0, 10, "priority", "asc", SORTS, "createdAt");
        assertThat(p.getSort().getOrderFor("priorityRank").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void rejectsUnknownSortField() {
        assertThatThrownBy(() -> PageRequests.of(0, 10, "password", null, SORTS, "createdAt"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsBadDirection() {
        assertThatThrownBy(() -> PageRequests.of(0, 10, "createdAt", "sideways", SORTS, "createdAt"))
                .isInstanceOf(BadRequestException.class);
    }
}
