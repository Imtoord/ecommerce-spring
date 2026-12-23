package com.tarek.ecommerce.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds the response envelopes the Node controllers send. */
public final class Responses {

    private Responses() {
    }

    /** { success: true, data: ... } */
    public static Map<String, Object> ok(Object data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("data", data);
        return body;
    }

    /** { success: true, message: "...", data: ... } */
    public static Map<String, Object> ok(String message, Object data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("message", message);
        body.put("data", data);
        return body;
    }

    /** { success: true, message: "..." } */
    public static Map<String, Object> message(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("message", message);
        return body;
    }

    /** { success: true, results, pagination, data: [...] } */
    public static Map<String, Object> paged(List<?> data, Pagination pagination) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("results", data.size());
        body.put("pagination", pagination);
        body.put("data", data);
        return body;
    }
}
