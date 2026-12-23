package com.tarek.ecommerce.util;

/** The pagination block the Node ApiFeatures returns. */
public record Pagination(long total, int page, int limit, int pages, Integer next, Integer prev) {

    public static Pagination of(long total, int page, int limit) {
        int pages = limit <= 0 ? 0 : (int) Math.ceil((double) total / limit);
        Integer next = page < pages ? page + 1 : null;
        Integer prev = page > 1 ? page - 1 : null;
        return new Pagination(total, page, limit, pages, next, prev);
    }
}
