package com.tarek.ecommerce.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tarek.ecommerce.entity.User;

import java.time.Instant;
import java.util.List;

/** The user document as the Node API returns it, minus the password hash and the token list. */
public record UserResponse(
        Long id,
        String username,
        String email,
        String firstName,
        String lastName,
        String slug,
        String profileImage,
        boolean active,
        String role,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<Long> wishList,
        List<AddressResponse> addresses,
        Instant createdAt,
        Instant updatedAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getSlug(),
                user.getProfileImage(),
                user.isActive(),
                user.getRole().name(),
                user.getWishList() == null ? null : user.getWishList().stream().map(p -> p.getId()).toList(),
                user.getAddresses() == null ? List.of()
                        : user.getAddresses().stream().map(AddressResponse::from).toList(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}
