package com.tarek.ecommerce.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String host, String uploadsDir, Jwt jwt, Seed seed, Error error) {

    public record Jwt(String secret, String expiresIn) {}

    public record Seed(boolean enabled) {}

    public record Error(boolean includeStack) {}
}
