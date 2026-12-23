package com.tarek.ecommerce.exception;

/**
 * The error envelope the Node API returns: { "err": { "status", "statusCode", "message" } }.
 * A stack trace is added only when app.error.include-stack is true.
 */
public record ErrorBody(Err err) {

    public record Err(String status, int statusCode, String message, String stack) {}
}
