package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.LoginRequest;
import com.tarek.ecommerce.dto.request.SignupRequest;
import com.tarek.ecommerce.dto.response.AuthResponse;
import com.tarek.ecommerce.service.AuthService;
import com.tarek.ecommerce.service.ImageStorageService;
import com.tarek.ecommerce.util.Responses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final ImageStorageService imageStorage;

    public AuthController(AuthService authService, ImageStorageService imageStorage) {
        this.authService = authService;
        this.imageStorage = imageStorage;
    }

    @PostMapping(value = "/signup", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(authService.signup(request)));
    }

    /** Same endpoint for a multipart form, where profileImage is an uploaded file (Node's multer field). */
    @PostMapping(value = "/signup", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> signupMultipart(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam(required = false) String confirmPassword,
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestPart(required = false) MultipartFile profileImage) {

        String imageUrl = imageStorage.store(profileImage, "users", "user", 226, 226);
        SignupRequest request = new SignupRequest(username, email, password, confirmPassword,
                firstName, lastName, imageUrl);
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(authService.signup(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(Responses.ok(response));
    }

    @DeleteMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7).trim() : null;
        authService.logout(token);
        return ResponseEntity.ok(Map.of("success", true,
                "data", Map.of("message", "Logout successfully")));
    }
}
