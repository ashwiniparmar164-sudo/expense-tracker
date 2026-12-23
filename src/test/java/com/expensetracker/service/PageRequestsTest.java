package com.expensetracker.service;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PageRequestsTest {

    private static final Map<String, String> ALLOWED = Map.of("date", "expenseDate", "amount", "amount");
    private static final Sort DEFAULT = Sort.by(Sort.Direction.DESC, "expenseDate");

    @Test
    void mapsPublicSortNamesToEntityFields() {
        Pageable result = PageRequests.sanitize(PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "amount")), ALLOWED, DEFAULT);

        assertThat(result.getSort().getOrderFor("amount").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(result.getSort().getOrderFor("id")).isNotNull(); // stable tie-breaker
    }

    @Test
    void unknownSortFieldsFallBackToDefault() {
        // e.g. an attacker trying to sort by a field that is not exposed
        Pageable result = PageRequests.sanitize(PageRequest.of(0, 10, Sort.by("user.password")), ALLOWED, DEFAULT);

        assertThat(result.getSort().getOrderFor("user.password")).isNull();
        assertThat(result.getSort().getOrderFor("expenseDate").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void pageSizeIsCapped() {
        Pageable result = PageRequests.sanitize(PageRequest.of(0, 5000), ALLOWED, DEFAULT);

        assertThat(result.getPageSize()).isEqualTo(PageRequests.MAX_PAGE_SIZE);
    }
}
