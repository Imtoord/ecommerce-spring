package com.tarek.ecommerce;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthFlowTest extends ApiTestSupport {

    @Test
    @DisplayName("signup returns 201 with the user and a token, and never the password")
    void signupReturnsToken() throws Exception {
        String username = unique("signup");
        Map<String, Object> payload = Map.of(
                "username", username,
                "email", username + "@test.local",
                "password", "Password@123");

        MvcResult result = mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.username").value(username))
                .andExpect(jsonPath("$.data.user.role").value("user"))
                .andExpect(jsonPath("$.data.user.slug").value(username))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andReturn();

        assertThat(read(result).path("data").path("token").asText()).hasSizeGreaterThan(20);
    }

    @Test
    @DisplayName("a duplicate username is rejected with 400")
    void duplicateUsernameRejected() throws Exception {
        String username = unique("dupe");
        signup(username);

        Map<String, Object> payload = Map.of(
                "username", username,
                "email", username + "-other@test.local",
                "password", "Password@123");

        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.err.message").value("User already exists"));
    }

    @Test
    @DisplayName("a password shorter than 8 characters fails bean validation")
    void shortPasswordRejected() throws Exception {
        Map<String, Object> payload = Map.of(
                "username", unique("short"),
                "email", unique("short") + "@test.local",
                "password", "short");

        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.err.message").value(org.hamcrest.Matchers.containsString("password")));
    }

    @Test
    @DisplayName("login works with the username and with the email")
    void loginWithUsernameAndEmail() throws Exception {
        String username = unique("login");
        signup(username);

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", username, "password", "Password@123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", username + "@test.local", "password", "Password@123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.username").value(username));
    }

    @Test
    @DisplayName("a wrong password is a 401")
    void wrongPasswordRejected() throws Exception {
        String username = unique("wrongpw");
        signup(username);

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", username, "password", "Password@999"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.err.message").value("Invalid password"));
    }

    @Test
    @DisplayName("/api/users/me needs a token")
    void meRequiresToken() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.err.message").value("Please login to access this resource"));
    }

    @Test
    @DisplayName("/api/users/me returns the signed-in profile")
    void meReturnsProfile() throws Exception {
        String username = unique("me");
        String token = signup(username);

        mvc.perform(get("/api/users/me").header("Authorization", bearer(token)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.username").value(username))
                .andExpect(jsonPath("$.data.email").value(username + "@test.local"));
    }

    @Test
    @DisplayName("a garbage token is refused")
    void invalidTokenRefused() throws Exception {
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.err.message").value("Invalid token, please login again"));
    }

    @Test
    @DisplayName("logout revokes only the token that was used")
    void logoutRevokesToken() throws Exception {
        String username = unique("logout");
        String token = signup(username);
        String secondToken = login(username, "Password@123");

        mvc.perform(delete("/api/auth/logout").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message").value("Logout successfully"));

        mvc.perform(get("/api/users/me").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/users/me").header("Authorization", bearer(secondToken)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("changing the password issues a new token and kills the old one")
    void changePasswordRevokesOldTokens() throws Exception {
        String username = unique("changepw");
        String token = signup(username);

        Map<String, Object> payload = new HashMap<>();
        payload.put("currentPassword", "Password@123");
        payload.put("newPassword", "Password@456");
        payload.put("confirmPassword", "Password@456");

        MvcResult result = mvc.perform(put("/api/users/changePassword")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("password updated successfully"))
                .andReturn();

        JsonNode body = read(result);
        String freshToken = body.path("data").path("token").asText();
        assertThat(freshToken).isNotBlank();

        mvc.perform(get("/api/users/me").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").header("Authorization", bearer(freshToken)))
                .andExpect(status().isCreated());
        login(username, "Password@456");
    }
}
