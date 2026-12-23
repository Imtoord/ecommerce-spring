package com.tarek.ecommerce.security;

import com.tarek.ecommerce.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class JwtService {

    private static final Pattern TTL = Pattern.compile("^(\\d+)\\s*([smhd])?$", Pattern.CASE_INSENSITIVE);

    private final SecretKey key;
    private final Duration ttl;

    public JwtService(AppProperties properties) {
        String secret = properties.jwt().secret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret must be at least 32 bytes long for HS256 (set APP_JWT_SECRET)");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttl = parseTtl(properties.jwt().expiresIn());
    }

    public String generate(Long userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .id(java.util.UUID.randomUUID().toString())
                .claim("id", userId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    /** @throws JwtException when the signature is bad, the token is malformed or it expired */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Duration ttl() {
        return ttl;
    }

    /** Accepts the jsonwebtoken style values used by the Node app: "7d", "12h", "30m", "45s" or plain seconds. */
    static Duration parseTtl(String value) {
        if (value == null || value.isBlank()) {
            return Duration.ofDays(7);
        }
        Matcher matcher = TTL.matcher(value.trim());
        if (!matcher.matches()) {
            throw new IllegalStateException("app.jwt.expires-in must look like 7d, 12h, 30m or 45s, got: " + value);
        }
        long amount = Long.parseLong(matcher.group(1));
        String unit = matcher.group(2) == null ? "s" : matcher.group(2).toLowerCase();
        return switch (unit) {
            case "d" -> Duration.ofDays(amount);
            case "h" -> Duration.ofHours(amount);
            case "m" -> Duration.ofMinutes(amount);
            default -> Duration.ofSeconds(amount);
        };
    }
}
