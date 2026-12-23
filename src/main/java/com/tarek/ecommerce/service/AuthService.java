package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.LoginRequest;
import com.tarek.ecommerce.dto.request.SignupRequest;
import com.tarek.ecommerce.dto.response.AuthResponse;
import com.tarek.ecommerce.dto.response.UserResponse;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.entity.UserToken;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.UserRepository;
import com.tarek.ecommerce.repository.UserTokenRepository;
import com.tarek.ecommerce.security.JwtService;
import com.tarek.ecommerce.util.Slugs;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String defaultProfileImage;

    public AuthService(UserRepository userRepository,
                       UserTokenRepository tokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       com.tarek.ecommerce.config.AppProperties properties) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.defaultProfileImage = properties.host() + "/users/av.png";
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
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
        user.setProfileImage(request.profileImage() == null || request.profileImage().isBlank()
                ? defaultProfileImage
                : request.profileImage());

        User saved = userRepository.save(user);
        String token = issueToken(saved);
        return new AuthResponse(UserResponse.from(saved), token);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user;
        if (request.username() != null && !request.username().isBlank()) {
            user = userRepository.findByUsername(request.username()).orElse(null);
        } else if (request.email() != null && !request.email().isBlank()) {
            user = userRepository.findByEmail(request.email()).orElse(null);
        } else {
            throw ApiException.badRequest("Username or email is required");
        }

        if (user == null) {
            throw ApiException.notFound("User not found");
        }
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw ApiException.unauthorized("Invalid password");
        }
        if (!user.isActive()) {
            throw ApiException.unauthorized("User is not active");
        }

        String token = issueToken(user);
        return new AuthResponse(UserResponse.from(user), token);
    }

    /** Removes the presented token only, so other devices stay signed in - same as the Node logout. */
    @Transactional
    public void logout(String rawToken) {
        if (rawToken != null) {
            tokenRepository.findByToken(rawToken).ifPresent(tokenRepository::delete);
        }
    }

    private String issueToken(User user) {
        String token = jwtService.generate(user.getId());
        tokenRepository.save(new UserToken(user, token));
        return token;
    }
}
