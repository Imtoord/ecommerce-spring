package com.tarek.ecommerce;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Shared plumbing for the MockMvc tests. The "test" profile runs the real Flyway
 * migrations against H2 in MySQL mode and then validates the entities against
 * that schema, and the demo seed runs once per context.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    protected static final String ADMIN_EMAIL = "admin@shop.test";
    protected static final String ADMIN_PASSWORD = "Admin@12345";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    protected String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    protected String bearer(String token) {
        return "Bearer " + token;
    }

    protected JsonNode read(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        return body.isBlank() ? json.nullNode() : json.readTree(body);
    }

    /** Registers a fresh customer and returns the issued JWT. */
    protected String signup(String username) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("username", username);
        payload.put("email", username + "@test.local");
        payload.put("password", "Password@123");
        payload.put("firstName", "Test");
        payload.put("lastName", "User");

        MvcResult result = mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andReturn();
        JsonNode body = read(result);
        if (result.getResponse().getStatus() != 201) {
            throw new IllegalStateException("signup failed: " + body);
        }
        return body.path("data").path("token").asText();
    }

    protected String login(String usernameOrEmail, String password) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        if (usernameOrEmail.contains("@")) {
            payload.put("email", usernameOrEmail);
        } else {
            payload.put("username", usernameOrEmail);
        }
        payload.put("password", password);
        MvcResult result = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andReturn();
        JsonNode body = read(result);
        if (result.getResponse().getStatus() != 200) {
            throw new IllegalStateException("login failed: " + body);
        }
        return body.path("data").path("token").asText();
    }

    protected String adminToken() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    /** Creates a category as the admin and returns its id. */
    protected long createCategory(String token, String name) throws Exception {
        Map<String, Object> payload = Map.of("name", name, "image", "https://example.test/cat.png");
        MvcResult result = mvc.perform(post("/api/categories")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andReturn();
        JsonNode body = read(result);
        if (result.getResponse().getStatus() != 201) {
            throw new IllegalStateException("category create failed: " + body);
        }
        return body.path("data").path("id").asLong();
    }

    /** Creates a product under the given category and returns its id. */
    protected long createProduct(String token, long categoryId, String title, String price) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("title", title);
        payload.put("description", "A product created by the test suite so the endpoints have something real to work with.");
        payload.put("quantity", 10);
        payload.put("price", price);
        payload.put("imageCover", "https://example.test/cover.jpg");
        payload.put("categoryId", categoryId);
        payload.put("colors", new String[]{"Black"});

        MvcResult result = mvc.perform(post("/api/products")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andReturn();
        JsonNode body = read(result);
        if (result.getResponse().getStatus() != 201) {
            throw new IllegalStateException("product create failed: " + body);
        }
        return body.path("data").path("id").asLong();
    }
}
