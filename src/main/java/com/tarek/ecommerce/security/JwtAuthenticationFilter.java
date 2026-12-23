package com.tarek.ecommerce.security;

import com.tarek.ecommerce.entity.Role;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.exception.RestAuthenticationEntryPoint;
import com.tarek.ecommerce.repository.UserRepository;
import com.tarek.ecommerce.repository.UserTokenRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Bearer-token authentication. Mirrors the Node `protect` middleware, including its
 * checks that the token is still stored on the user (logout revokes it), that the
 * account is active, and that the password has not changed after the token was issued.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final UserTokenRepository tokenRepository;
    private final RestAuthenticationEntryPoint entryPoint;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   UserRepository userRepository,
                                   UserTokenRepository tokenRepository,
                                   RestAuthenticationEntryPoint entryPoint) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring("Bearer ".length()).trim();
        Claims claims;
        try {
            claims = jwtService.parse(token);
        } catch (ExpiredJwtException ex) {
            entryPoint.write(response, HttpStatus.UNAUTHORIZED, "Session expired, please login again");
            return;
        } catch (JwtException | IllegalArgumentException ex) {
            entryPoint.write(response, HttpStatus.UNAUTHORIZED, "Invalid token, please login again");
            return;
        }

        Long userId;
        try {
            userId = Long.valueOf(claims.getSubject());
        } catch (NumberFormatException ex) {
            entryPoint.write(response, HttpStatus.UNAUTHORIZED, "Invalid token, please login again");
            return;
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            entryPoint.write(response, HttpStatus.UNAUTHORIZED, "User not found, please login again");
            return;
        }
        if (!tokenRepository.existsByToken(token)) {
            entryPoint.write(response, HttpStatus.UNAUTHORIZED, "Session expired, please login again");
            return;
        }
        if (!user.isActive()) {
            entryPoint.write(response, HttpStatus.UNAUTHORIZED, "User is not active");
            return;
        }
        if (user.getPasswordChangedAt() != null && claims.getIssuedAt() != null
                && user.getPasswordChangedAt().isAfter(claims.getIssuedAt().toInstant())) {
            entryPoint.write(response, HttpStatus.UNAUTHORIZED, "User recently changed password");
            return;
        }

        Role role = user.getRole();
        AuthUser principal = new AuthUser(user.getId(), user.getUsername(), user.getEmail(), role);
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role.name().toUpperCase())));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        chain.doFilter(request, response);
    }
}
