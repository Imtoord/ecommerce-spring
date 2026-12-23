package com.tarek.ecommerce;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReviewTest extends ApiTestSupport {

    @Test
    @DisplayName("saving a review recomputes the product average rating and review count")
    void reviewUpdatesProductRating() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("RevCat"));
        long productId = createProduct(admin, categoryId, unique("Reviewed"), "20.00");

        String customer = signup(unique("reviewer"));
        mvc.perform(post("/api/products/" + productId + "/reviews")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("title", "Solid", "rating", 4))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(4))
                .andExpect(jsonPath("$.data.product").value(productId));

        mvc.perform(get("/api/products/" + productId).header("Authorization", bearer(admin)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.reviewCount").value(1))
                .andExpect(jsonPath("$.data.averageRating").value(4.00))
                .andExpect(jsonPath("$.data.reviews[0].rating").value(4))
                .andExpect(jsonPath("$.data.reviews[0].user.username").isNotEmpty());

        String secondCustomer = signup(unique("reviewer2"));
        mvc.perform(post("/api/products/" + productId + "/reviews")
                        .header("Authorization", bearer(secondCustomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("rating", 2))))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/products/" + productId).header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.data.reviewCount").value(2))
                .andExpect(jsonPath("$.data.averageRating").value(3.00));
    }

    @Test
    @DisplayName("one review per user per product")
    void duplicateReviewRejected() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("DupCat"));
        long productId = createProduct(admin, categoryId, unique("DupReviewed"), "20.00");

        String customer = signup(unique("dupReviewer"));
        String payload = json.writeValueAsString(Map.of("rating", 5));

        mvc.perform(post("/api/products/" + productId + "/reviews")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/products/" + productId + "/reviews")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.err.message").value("You already reviewed this product!!!!"));
    }

    @Test
    @DisplayName("a rating outside 1..5 is rejected")
    void ratingRangeEnforced() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("RangeCat"));
        long productId = createProduct(admin, categoryId, unique("RangeReviewed"), "20.00");
        String customer = signup(unique("ranger"));

        mvc.perform(post("/api/products/" + productId + "/reviews")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("rating", 9))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("another user cannot edit someone else's review")
    void onlyOwnerCanEdit() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("OwnCat"));
        long productId = createProduct(admin, categoryId, unique("Owned"), "20.00");

        String author = signup(unique("author"));
        var result = mvc.perform(post("/api/products/" + productId + "/reviews")
                        .header("Authorization", bearer(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("rating", 5))))
                .andExpect(status().isCreated())
                .andReturn();
        long reviewId = read(result).path("data").path("id").asLong();

        String stranger = signup(unique("stranger"));
        mvc.perform(put("/api/reviews/" + reviewId)
                        .header("Authorization", bearer(stranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("rating", 1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.err.message").value("You can't modify this review"));
    }
}
