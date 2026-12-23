package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.ForgotPasswordRequest;
import com.tarek.ecommerce.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Port of the Node forget-password flow. The two browser-facing routes answer with
 * small HTML pages, like the EJS views the Node app renders.
 */
@RestController
@RequestMapping("/api/forgetpassword")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> requestReset(@Valid @RequestBody ForgotPasswordRequest request) {
        String link = passwordResetService.requestReset(request.email());
        Map<String, Object> body = new LinkedHashMap<>();
        if (link == null) {
            body.put("success", false);
            body.put("message", "User not found.");
            return ResponseEntity.ok(body);
        }
        body.put("success", true);
        body.put("message", "Email sent successfully.");
        return ResponseEntity.ok(body);
    }

    @GetMapping(value = "/{email}/{token}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> resetPage(@PathVariable String email, @PathVariable String token) {
        if (!passwordResetService.isTokenValid(email, token)) {
            return ResponseEntity.ok(page("Invalid token", "<p class=\"error\">Invalid token.</p>"));
        }
        String form = """
                <p>Choose a new password for <strong>%s</strong>.</p>
                <form method="post" action="/api/forgetpassword/%s/%s">
                  <label>New password <input type="password" name="password" minlength="8" required></label>
                  <label>Confirm password <input type="password" name="confirmPassword" minlength="8" required></label>
                  <button type="submit">Update password</button>
                </form>
                """.formatted(email, email, token);
        return ResponseEntity.ok(page("Reset password", form));
    }

    @PostMapping(value = "/{email}/{token}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> updatePassword(@PathVariable String email,
                                                 @PathVariable String token,
                                                 @RequestParam String password,
                                                 @RequestParam(required = false) String confirmPassword) {
        try {
            passwordResetService.resetPassword(email, token, password, confirmPassword);
            return ResponseEntity.ok(page("Password updated", "<p class=\"success\">Password updated successfully.</p>"));
        } catch (RuntimeException ex) {
            return ResponseEntity.ok(page("Reset password", "<p class=\"error\">" + ex.getMessage() + "</p>"));
        }
    }

    private String page(String title, String body) {
        return """
                <!doctype html>
                <html lang="en"><head><meta charset="utf-8"><title>%s</title>
                <style>
                  body{font-family:system-ui,sans-serif;max-width:32rem;margin:4rem auto;padding:0 1rem;color:#1f2937}
                  label{display:block;margin:.75rem 0}
                  input{display:block;width:100%%;padding:.5rem;margin-top:.25rem;border:1px solid #d1d5db;border-radius:.375rem}
                  button{padding:.6rem 1rem;border:0;border-radius:.375rem;background:#111827;color:#fff;cursor:pointer}
                  .error{color:#b91c1c}.success{color:#15803d}
                </style></head>
                <body><h1>%s</h1>%s</body></html>
                """.formatted(title, title, body);
    }
}
