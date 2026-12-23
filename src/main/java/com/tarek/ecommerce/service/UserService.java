package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.ChangePasswordRequest;
import com.tarek.ecommerce.dto.request.SignupRequest;
import com.tarek.ecommerce.dto.request.UpdateUserRequest;
import com.tarek.ecommerce.dto.response.AuthResponse;
import com.tarek.ecommerce.dto.response.UserResponse;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.entity.UserToken;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.UserRepository;
import com.tarek.ecommerce.repository.UserTokenRepository;
import com.tarek.ecommerce.security.JwtService;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import com.tarek.ecommerce.util.Slugs;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository userRepository,
                       UserTokenRepository tokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public PageResult<UserResponse> list(org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params));
        Specification<User> specification = features.specification();
        Page<User> page = userRepository.findAll(specification, features.pageable());
        return new PageResult<>(
                page.getContent().stream().map(UserResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        return UserResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public UserResponse getMe(Long id) {
        return UserResponse.from(find(id));
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = find(id);
        if (request.username() != null && !request.username().isBlank()
                && !request.username().equals(user.getUsername())) {
            if (userRepository.existsByUsername(request.username())) {
                throw ApiException.badRequest("User already exists");
            }
            user.setUsername(request.username());
            user.setSlug(Slugs.slugify(request.username()));
        }
        if (request.email() != null && !request.email().isBlank() && !request.email().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.email())) {
                throw ApiException.badRequest("email already exists");
            }
            user.setEmail(request.email());
        }
        if (request.firstName() != null) {
            user.setFirstName(request.firstName());
        }
        if (request.lastName() != null) {
            user.setLastName(request.lastName());
        }
        if (request.profileImage() != null) {
            user.setProfileImage(request.profileImage());
        }
        return UserResponse.from(userRepository.save(user));
    }

    /** Admin creation path (POST /api/users) - same rules as signup. */
    @Transactional
    public UserResponse create(SignupRequest request) {
        if (request.confirmPassword() != null && !request.confirmPassword().equals(request.password())) {
            throw ApiException.badRequest("confirmPassword must match password");
        }
        if (userRepository.existsByUsername(request.username())) {
            throw ApiException.badRequest("User already exists");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw ApiException.badRequest("email already exists");
        }
        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setSlug(Slugs.slugify(request.username()));
        user.setProfileImage(request.profileImage());
        return UserResponse.from(userRepository.save(user));
    }

    /**
     * Changes the password of the logged-in user and issues a fresh token.
     * Every token minted before the change is rejected by JwtAuthenticationFilter,
     * which is how the Node app invalidates old sessions after a password change.
     */
    @Transactional
    public AuthResponse changePassword(Long userId, ChangePasswordRequest request) {
        User user = find(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw ApiException.unauthorized("current password is incorrect");
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw ApiException.badRequest("confirmPassword must match newPassword");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        User saved = userRepository.save(user);

        // every session opened with the old password is closed
        tokenRepository.deleteByUserId(saved.getId());
        String token = jwtService.generate(saved.getId());
        tokenRepository.save(new UserToken(saved, token));
        return new AuthResponse(UserResponse.from(saved), token);
    }

    /** Admin path: change another user's password (PUT /api/users/changePassword/{id}). */
    @Transactional
    public void changePasswordFor(Long userId, ChangePasswordRequest request) {
        User user = find(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw ApiException.unauthorized("current password is incorrect");
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw ApiException.badRequest("confirmPassword must match newPassword");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        userRepository.save(user);
        tokenRepository.deleteByUserId(userId);
    }

    /** Toggles the active flag - the Node DELETE /api/users/{id} soft-deletes this way. */
    @Transactional
    public UserResponse toggleActive(Long id) {
        User user = find(id);
        user.setActive(!user.isActive());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void delete(Long id) {
        User user = find(id);
        userRepository.delete(user);
    }

    public User find(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("User not found"));
    }
}
