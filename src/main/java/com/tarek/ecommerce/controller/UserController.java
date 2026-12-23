package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.ChangePasswordRequest;
import com.tarek.ecommerce.dto.request.SignupRequest;
import com.tarek.ecommerce.dto.request.UpdateUserRequest;
import com.tarek.ecommerce.dto.response.AuthResponse;
import com.tarek.ecommerce.dto.response.UserResponse;
import com.tarek.ecommerce.security.AuthUser;
import com.tarek.ecommerce.service.ImageStorageService;
import com.tarek.ecommerce.service.UserService;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.ResponseShaper;
import com.tarek.ecommerce.util.Responses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final ImageStorageService imageStorage;
    private final ResponseShaper shaper;

    public UserController(UserService userService, ImageStorageService imageStorage, ResponseShaper shaper) {
        this.userService = userService;
        this.imageStorage = imageStorage;
        this.shaper = shaper;
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal AuthUser principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(userService.getMe(principal.id())));
    }

    @PutMapping(value = "/updateUser", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> updateMe(@AuthenticationPrincipal AuthUser principal,
                                                        @Valid @RequestBody UpdateUserRequest request) {
        UserResponse user = userService.update(principal.id(), request);
        return ResponseEntity.ok(Responses.ok("user  updated successfully", user));
    }

    @PutMapping(value = "/updateUser", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> updateMeMultipart(
            @AuthenticationPrincipal AuthUser principal,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestPart(required = false) MultipartFile profileImage) {

        String imageUrl = imageStorage.store(profileImage, "users", "user", 226, 226);
        UserResponse user = userService.update(principal.id(),
                new UpdateUserRequest(username, email, firstName, lastName, imageUrl));
        return ResponseEntity.ok(Responses.ok("user  updated successfully", user));
    }

    @PutMapping("/changePassword")
    public ResponseEntity<Map<String, Object>> changeMyPassword(@AuthenticationPrincipal AuthUser principal,
                                                                @Valid @RequestBody ChangePasswordRequest request) {
        AuthResponse response = userService.changePassword(principal.id(), request);
        return ResponseEntity.ok(Map.of("success", true, "message", "password updated successfully",
                "data", response));
    }

    // ---- admin ----

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> list(@RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        PageResult<UserResponse> result = userService.list(params);
        List<Object> data = shaper.shape(result.content(), new ApiFeatures(ApiFeatures.from(params)).fields());
        return ResponseEntity.ok(Responses.paged(data, result.pagination()));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("User create successfully", userService.create(request)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createMultipart(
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
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("User create successfully", userService.create(request)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(userService.get(id)));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id,
                                                      @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(Responses.ok("User  updated successfully", userService.update(id, request)));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateMultipart(
            @PathVariable Long id,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestPart(required = false) MultipartFile profileImage) {

        String imageUrl = imageStorage.store(profileImage, "users", "user", 226, 226);
        return ResponseEntity.ok(Responses.ok("User  updated successfully",
                userService.update(id, new UpdateUserRequest(username, email, firstName, lastName, imageUrl))));
    }

    /** Node soft-deletes: DELETE /api/users/{id} toggles the active flag. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deactivate(@PathVariable Long id) {
        return ResponseEntity.ok(Responses.ok("User  updated successfully", userService.toggleActive(id)));
    }

    @DeleteMapping("/un-active/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> toggleActive(@PathVariable Long id) {
        return ResponseEntity.ok(Responses.ok("User  updated successfully", userService.toggleActive(id)));
    }

    @PostMapping("/changePassword/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> changePasswordFor(@PathVariable Long id,
                                                                 @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePasswordFor(id, request);
        return ResponseEntity.ok(Map.of("success", true, "message", "password updated successfully"));
    }
}
