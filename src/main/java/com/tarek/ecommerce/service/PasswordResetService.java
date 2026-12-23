package com.tarek.ecommerce.service;

import com.tarek.ecommerce.config.AppProperties;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * The Node forget-password flow: a one-hour JWT signed with SECRET_KEY + the current
 * password hash (so it dies when the password changes), emailed as a reset link.
 * Without mail configured the link is logged instead of sent.
 */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final long TTL_MINUTES = 60;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties properties;

    public PasswordResetService(UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                ObjectProvider<JavaMailSender> mailSender,
                                AppProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.properties = properties;
    }

    /** @return the reset link, or null when the email is unknown */
    @Transactional(readOnly = true)
    public String requestReset(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return null;
        }
        String token = buildToken(user);
        String link = "%s/api/forgetpassword/%s/%s".formatted(
                trimTrailingSlash(properties.host()), urlEncode(email), token);
        send(email, link);
        return link;
    }

    @Transactional(readOnly = true)
    public boolean isTokenValid(String email, String token) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return false;
        }
        try {
            Jwts.parser().verifyWith(keyFor(user)).build().parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    @Transactional
    public void resetPassword(String email, String token, String password, String confirmPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> com.tarek.ecommerce.exception.ApiException.notFound("User not found."));
        if (!isTokenValid(email, token)) {
            throw com.tarek.ecommerce.exception.ApiException.badRequest("Invalid token.");
        }
        if (password == null || password.length() < 8) {
            throw com.tarek.ecommerce.exception.ApiException.badRequest("password must be at least 8 characters");
        }
        if (confirmPassword != null && !password.equals(confirmPassword)) {
            throw com.tarek.ecommerce.exception.ApiException.badRequest("Passwords do not match.");
        }
        user.setPassword(passwordEncoder.encode(password));
        user.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        userRepository.save(user);
    }

    private String buildToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(TTL_MINUTES, ChronoUnit.MINUTES)))
                .signWith(keyFor(user))
                .compact();
    }

    private SecretKey keyFor(User user) {
        String material = properties.jwt().secret() + user.getPassword();
        return Keys.hmacShaKeyFor(material.getBytes(StandardCharsets.UTF_8));
    }

    private void send(String email, String link) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.info("Password reset link for {}: {}", email, link);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("Reset Password");
            message.setText("Click " + link + " to reset your password. The link expires in one hour.");
            sender.send(message);
        } catch (RuntimeException ex) {
            // A mail outage must not break the request: the link is still logged for the operator.
            log.warn("Could not send the reset email to {}, link: {}", email, link, ex);
        }
    }

    private String urlEncode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String trimTrailingSlash(String value) {
        return value != null && value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
