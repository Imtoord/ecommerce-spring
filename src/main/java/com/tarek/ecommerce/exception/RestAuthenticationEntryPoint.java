package com.tarek.ecommerce.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

import java.io.IOException;

/** Answers unauthenticated requests with the same { "err": ... } envelope as everything else. */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;
    private final ObjectProvider<RequestMappingHandlerMapping> handlerMapping;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper,
                                        ObjectProvider<RequestMappingHandlerMapping> handlerMapping) {
        this.objectMapper = objectMapper;
        this.handlerMapping = handlerMapping;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        // An /api path with no handler at all is a 404, exactly like app.all('*') in the Node app,
        // not a 401: there is nothing here to authenticate for.
        if (hasNoHandler(request)) {
            write(response, HttpStatus.NOT_FOUND,
                    "can not found " + request.getMethod() + " => " + path(request));
            return;
        }
        String message = (String) request.getAttribute("auth.error");
        if (message == null) {
            message = "Please login to access this resource";
        }
        write(response, HttpStatus.UNAUTHORIZED, message);
    }

    private boolean hasNoHandler(HttpServletRequest request) {
        String path = path(request);
        if (!path.startsWith("/api/")) {
            return false;
        }
        RequestMappingHandlerMapping mapping = handlerMapping.getIfAvailable();
        if (mapping == null) {
            return false;
        }
        try {
            ServletRequestPathUtils.parseAndCache(request);
        } catch (RuntimeException ignored) {
            // already parsed, or nothing to parse: getHandler resolves the path itself
        }
        try {
            return mapping.getHandler(request) == null;
        } catch (Exception ex) {
            return false;
        }
    }

    private String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    public void write(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ErrorBody body = new ErrorBody(new ErrorBody.Err("fail", status.value(), message, null));
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
