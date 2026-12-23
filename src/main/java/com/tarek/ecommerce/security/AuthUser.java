package com.tarek.ecommerce.security;

import com.tarek.ecommerce.entity.Role;

/** The authenticated principal placed on the SecurityContext by JwtAuthenticationFilter. */
public record AuthUser(Long id, String username, String email, Role role) {

    public boolean isAdmin() {
        return role == Role.admin;
    }
}
