package com.expensetracker.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Turns the client's sort request into a safe one. Clients use public names
 * ("date", "amount"); only those listed in the whitelist are mapped to entity fields.
 * Anything else is ignored, so a crafted "sort" parameter can neither cause an error
 * nor sort by a field we don't want to expose.
 */
public final class PageRequests {

    public static final int MAX_PAGE_SIZE = 100;

    private PageRequests() {
    }

    public static Pageable sanitize(Pageable requested, Map<String, String> allowedSorts, Sort defaultSort) {
        List<Sort.Order> orders = new ArrayList<>();
        for (Sort.Order order : requested.getSort()) {
            String property = allowedSorts.get(order.getProperty());
            if (property != null) {
                orders.add(new Sort.Order(order.getDirection(), property));
            }
        }
        Sort sort = orders.isEmpty() ? defaultSort : Sort.by(orders);
        // Tie-breaker keeps page boundaries stable when many rows share a date or amount
        sort = sort.and(Sort.by(Sort.Direction.DESC, "id"));

        int size = Math.min(Math.max(requested.getPageSize(), 1), MAX_PAGE_SIZE);
        int page = Math.max(requested.getPageNumber(), 0);
        return PageRequest.of(page, size, sort);
    }
}
