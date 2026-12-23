package com.tarek.ecommerce.exception;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The Node app ends with app.all('*') which answers unknown routes with
 * 404 "can not found METHOD => URL". This reproduces that body for any path
 * that no controller matched.
 */
@RestController
public class NotFoundErrorController implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<ErrorBody> handle(HttpServletRequest request) {
        Object statusCode = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        HttpStatus status = statusCode == null
                ? HttpStatus.NOT_FOUND
                : HttpStatus.valueOf(Integer.parseInt(statusCode.toString()));

        if (status == HttpStatus.NOT_FOUND) {
            Object original = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
            String uri = original == null ? request.getRequestURI() : original.toString();
            String message = "can not found " + request.getMethod() + " => " + uri;
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorBody(new ErrorBody.Err("fail", 404, message, null)));
        }

        String message = String.valueOf(request.getAttribute(RequestDispatcher.ERROR_MESSAGE));
        String label = status.is4xxClientError() ? "fail" : "error";
        return ResponseEntity.status(status)
                .body(new ErrorBody(new ErrorBody.Err(label, status.value(), message, null)));
    }
}
