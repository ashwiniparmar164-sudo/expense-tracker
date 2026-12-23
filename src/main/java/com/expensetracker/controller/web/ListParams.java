package com.expensetracker.controller.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Paging and sorting state of a list page, plus helpers that build links which keep
 * the current filters when the user changes page or sort column.
 */
public final class ListParams {

    private static final Set<Integer> PAGE_SIZES = Set.of(10, 20, 50);

    private final String path;
    private final int page;
    private final int size;
    private final String sort;
    private final String dir;
    private final Map<String, Object> filters = new LinkedHashMap<>();

    public ListParams(String path, int page, int size, String sort, String dir) {
        this.path = path;
        this.page = Math.max(page, 0);
        this.size = PAGE_SIZES.contains(size) ? size : 10;
        this.sort = StringUtils.hasText(sort) ? sort : "date";
        this.dir = "asc".equalsIgnoreCase(dir) ? "asc" : "desc";
    }

    /** Remembers a filter value for links. Blank values are skipped. */
    public ListParams filter(String name, Object value) {
        if (value != null && StringUtils.hasText(value.toString())) {
            filters.put(name, value.toString().trim());
        }
        return this;
    }

    public Pageable toPageable() {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(dir), sort));
    }

    /** Link for page links: filters + size + sort; the template appends page=N. */
    public String getPageUrl() {
        return builder().queryParam("sort", sort).queryParam("dir", dir).build().encode().toUriString();
    }

    /** Link for a column header: same filters, sorted by that column (toggles direction if already sorted). */
    public String sortUrl(String column) {
        String nextDir = column.equals(sort) && "desc".equals(dir) ? "asc" : "desc";
        return builder().queryParam("sort", column).queryParam("dir", nextDir).build().encode().toUriString();
    }

    /** Link that keeps filters and sort but changes page size. */
    public String sizeUrl(int newSize) {
        UriComponentsBuilder b = UriComponentsBuilder.fromPath(path);
        filters.forEach(b::queryParam);
        return b.queryParam("size", newSize).queryParam("sort", sort).queryParam("dir", dir)
                .build().encode().toUriString();
    }

    private UriComponentsBuilder builder() {
        UriComponentsBuilder b = UriComponentsBuilder.fromPath(path);
        filters.forEach(b::queryParam);
        return b.queryParam("size", size);
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public String getSort() {
        return sort;
    }

    public String getDir() {
        return dir;
    }
}
