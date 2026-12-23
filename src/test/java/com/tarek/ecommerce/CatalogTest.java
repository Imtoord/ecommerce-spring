package com.tarek.ecommerce;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CatalogTest extends ApiTestSupport {

    @Test
    @DisplayName("only an admin can create a category")
    void categoryCreationIsAdminOnly() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("Cat"));
        assertThat(categoryId).isPositive();

        String customer = signup(unique("plainuser"));
        mvc.perform(post("/api/categories")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", unique("Nope")))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.err.message").value("You are not allwoed to access this route"));
    }

    @Test
    @DisplayName("the category list needs a token, like the Node route")
    void categoryListRequiresAuth() throws Exception {
        mvc.perform(get("/api/categories")).andExpect(status().isUnauthorized());

        String customer = signup(unique("lister"));
        mvc.perform(get("/api/categories").header("Authorization", bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.pagination.limit").value(100))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @DisplayName("product creation enforces the Joi rules: description length and discount below price")
    void productValidation() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("ValCat"));

        Map<String, Object> shortDescription = new HashMap<>();
        shortDescription.put("title", unique("Short"));
        shortDescription.put("description", "too short");
        shortDescription.put("quantity", 1);
        shortDescription.put("price", 10);
        shortDescription.put("imageCover", "https://example.test/c.jpg");
        shortDescription.put("categoryId", categoryId);

        mvc.perform(post("/api/products")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(shortDescription)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.err.message").value(org.hamcrest.Matchers.containsString("description")));

        Map<String, Object> badDiscount = new HashMap<>(shortDescription);
        badDiscount.put("title", unique("Discount"));
        badDiscount.put("description", "A description that is definitely long enough for the validator.");
        badDiscount.put("price", 100);
        badDiscount.put("priceAfterDiscount", 120);

        mvc.perform(post("/api/products")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(badDiscount)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.err.message").value("priceAfterDiscount must be less than price"));
    }

    @Test
    @DisplayName("a subcategory from another category is refused, as in the Node pre-save hook")
    void subCategoryMustBelongToCategory() throws Exception {
        String admin = adminToken();
        long categoryA = createCategory(admin, unique("CatA"));
        long categoryB = createCategory(admin, unique("CatB"));

        MvcResult sub = mvc.perform(post("/api/subcategories")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", unique("Sub"), "categoryId", categoryA))))
                .andExpect(status().isCreated())
                .andReturn();
        long subCategoryId = read(sub).path("data").path("id").asLong();

        Map<String, Object> payload = new HashMap<>();
        payload.put("title", unique("WrongSub"));
        payload.put("description", "A description that is definitely long enough for the validator.");
        payload.put("quantity", 3);
        payload.put("price", 25);
        payload.put("imageCover", "https://example.test/c.jpg");
        payload.put("categoryId", categoryB);
        payload.put("subcategoryIds", List.of(subCategoryId));

        mvc.perform(post("/api/products")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.err.message").value("subCategories not belong to this category "));
    }

    @Test
    @DisplayName("the product list paginates, sorts and reports the pagination block")
    void listPaginationAndSorting() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("PageCat"));
        createProduct(admin, categoryId, unique("Cheap"), "10.00");
        createProduct(admin, categoryId, unique("Pricey"), "900.00");

        mvc.perform(get("/api/categories/" + categoryId + "/products")
                        .param("sort", "price")
                        .param("limit", "1")
                        .param("page", "1")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagination.total").value(2))
                .andExpect(jsonPath("$.pagination.limit").value(1))
                .andExpect(jsonPath("$.pagination.pages").value(2))
                .andExpect(jsonPath("$.pagination.next").value(2))
                .andExpect(jsonPath("$.pagination.prev").doesNotExist())
                .andExpect(jsonPath("$.results").value(1))
                .andExpect(jsonPath("$.data[0].price").value(10.00));
    }

    @Test
    @DisplayName("range filters use the Node bracket syntax: price[gte]")
    void rangeFilter() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("FilterCat"));
        createProduct(admin, categoryId, unique("F1"), "15.00");
        createProduct(admin, categoryId, unique("F2"), "150.00");

        mvc.perform(get("/api/categories/" + categoryId + "/products")
                        .param("price[gte]", "100")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results").value(1))
                .andExpect(jsonPath("$.data[0].price").value(150.00));
    }

    @Test
    @DisplayName("?fields= trims the payload like Mongoose's .select()")
    void fieldSelection() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("FieldCat"));
        createProduct(admin, categoryId, unique("Fields"), "42.00");

        MvcResult result = mvc.perform(get("/api/categories/" + categoryId + "/products")
                        .param("fields", "title,price")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode first = read(result).path("data").get(0);
        assertThat(first.has("title")).isTrue();
        assertThat(first.has("price")).isTrue();
        assertThat(first.has("description")).isFalse();
        assertThat(first.has("imageCover")).isFalse();
    }

    @Test
    @DisplayName("product search matches title or description, case insensitively")
    void search() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("SearchCat"));
        String marker = unique("Zebra");
        createProduct(admin, categoryId, marker + " backpack", "30.00");

        mvc.perform(get("/api/products/search").param("keyword", marker.toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].title").value(marker + " backpack"));
    }

    @Test
    @DisplayName("deleting a product answers 204 and the product is gone")
    void deleteProduct() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("DelCat"));
        long productId = createProduct(admin, categoryId, unique("Doomed"), "12.00");

        mvc.perform(delete("/api/products/" + productId).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/products/" + productId).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.err.message").value("Product not found"));
    }

    @Test
    @DisplayName("the seeded catalogue is browsable without a token")
    void seededCatalogueIsPublic() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagination.total").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.data[0].category.name").isNotEmpty());
    }
}
