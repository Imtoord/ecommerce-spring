package com.tarek.ecommerce;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WishlistAddressTest extends ApiTestSupport {

    @Test
    @DisplayName("wishlist: add, list the populated products, reject a duplicate, remove")
    void wishlistFlow() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("WishCat"));
        long productId = createProduct(admin, categoryId, unique("Wished"), "99.00");

        String customer = signup(unique("wisher"));
        String payload = json.writeValueAsString(Map.of("productId", productId));

        mvc.perform(post("/api/wishList")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Product added to wishlist"));

        mvc.perform(get("/api/wishList").header("Authorization", bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wishList[0].id").value(productId))
                .andExpect(jsonPath("$.wishList[0].title").isNotEmpty());

        mvc.perform(post("/api/wishList")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.err.message").value("Product is already in wishlist"));

        mvc.perform(delete("/api/wishList/" + productId).header("Authorization", bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Product removed from wishlist"));

        mvc.perform(get("/api/wishList").header("Authorization", bearer(customer)))
                .andExpect(jsonPath("$.wishList").isEmpty());
    }

    @Test
    @DisplayName("addresses: add, list, remove")
    void addressFlow() throws Exception {
        String customer = signup(unique("addresser"));
        String payload = json.writeValueAsString(Map.of(
                "city", "Assiut",
                "phone", "01000000000",
                "alias", "Home",
                "details", "12 Nile street, second floor"));

        mvc.perform(post("/api/addresses")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Address added successfully"))
                .andExpect(jsonPath("$.addresses[0].city").value("Assiut"));

        var list = mvc.perform(get("/api/addresses").header("Authorization", bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addresses[0].alias").value("Home"))
                .andReturn();

        long addressId = read(list).path("addresses").get(0).path("id").asLong();

        mvc.perform(delete("/api/addresses/" + addressId).header("Authorization", bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Address removed successfully"));

        mvc.perform(get("/api/addresses").header("Authorization", bearer(customer)))
                .andExpect(jsonPath("$.addresses").isEmpty());
    }

    @Test
    @DisplayName("an address needs all four fields")
    void addressValidation() throws Exception {
        String customer = signup(unique("badaddress"));
        mvc.perform(post("/api/addresses")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("city", "Assiut"))))
                .andExpect(status().isBadRequest());
    }
}
