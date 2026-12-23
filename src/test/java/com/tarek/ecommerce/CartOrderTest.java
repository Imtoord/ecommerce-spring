package com.tarek.ecommerce;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import com.tarek.ecommerce.repository.ProductRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CartOrderTest extends ApiTestSupport {

    @Autowired
    private ProductRepository productRepository;

    @Test
    @DisplayName("adding the same product twice increments the quantity and the total")
    void addToCartAccumulates() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("CartCat"));
        long productId = createProduct(admin, categoryId, unique("CartItem"), "50.00");

        String customer = signup(unique("shopper"));
        String payload = json.writeValueAsString(Map.of("productId", productId));

        mvc.perform(post("/api/addToCarts")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.total_price").value(50.00))
                .andExpect(jsonPath("$.data.products[0].quantity").value(1));

        mvc.perform(post("/api/addToCarts")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.products[0].quantity").value(2))
                .andExpect(jsonPath("$.data.total_price").value(100.00))
                .andExpect(jsonPath("$.data.products[0].product_id.price").value(50.00));
    }

    @Test
    @DisplayName("applying a coupon stores the discounted total")
    void applyCoupon() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("CoupCat"));
        long productId = createProduct(admin, categoryId, unique("CoupItem"), "200.00");

        String customer = signup(unique("couponuser"));
        mvc.perform(post("/api/addToCarts")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("productId", productId))))
                .andExpect(status().isCreated());

        mvc.perform(put("/api/addToCarts/applycoupon")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("coupon", "SAVE10"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coupon_name").value("SAVE10"))
                .andExpect(jsonPath("$.data.total_price").value(200.00))
                .andExpect(jsonPath("$.data.total_price_after_discount").value(180.00));
    }

    @Test
    @DisplayName("checkout copies the cart into an order, cuts stock, raises sold and empties the cart")
    void checkoutFlow() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("OrderCat"));
        long productId = createProduct(admin, categoryId, unique("OrderItem"), "75.00");

        int stockBefore = productRepository.findById(productId).orElseThrow().getQuantity();
        int soldBefore = productRepository.findById(productId).orElseThrow().getSold();

        String customer = signup(unique("buyer"));
        mvc.perform(post("/api/addToCarts")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("productId", productId, "quantity", 3))))
                .andExpect(status().isCreated());

        MvcResult order = mvc.perform(post("/api/orders").header("Authorization", bearer(customer)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.total_price").value(225.00))
                .andExpect(jsonPath("$.data.paymentMethod").value("cash"))
                .andExpect(jsonPath("$.data.isPaid").value(false))
                .andExpect(jsonPath("$.data.cartItems[0].quantity").value(3))
                .andExpect(jsonPath("$.data.cartItems[0].price").value(75.00))
                .andReturn();

        long orderId = read(order).path("data").path("id").asLong();

        mvc.perform(get("/api/addToCarts").header("Authorization", bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagination.total").value(0));

        mvc.perform(get("/api/orders/" + orderId).header("Authorization", bearer(customer)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(orderId));

        assertThat(productRepository.findById(productId).orElseThrow().getQuantity())
                .isEqualTo(stockBefore - 3);
        assertThat(productRepository.findById(productId).orElseThrow().getSold())
                .isEqualTo(soldBefore + 3);
    }

    @Test
    @DisplayName("checking out without a cart is a 404")
    void checkoutWithoutCart() throws Exception {
        String customer = signup(unique("emptycart"));
        mvc.perform(post("/api/orders").header("Authorization", bearer(customer)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.err.message").value("user not have cart"));
    }

    @Test
    @DisplayName("another customer's order is not readable")
    void orderIsPrivate() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin, unique("PrivCat"));
        long productId = createProduct(admin, categoryId, unique("PrivItem"), "30.00");

        String owner = signup(unique("owner"));
        mvc.perform(post("/api/addToCarts")
                        .header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("productId", productId))))
                .andExpect(status().isCreated());
        MvcResult order = mvc.perform(post("/api/orders").header("Authorization", bearer(owner)))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = read(order).path("data").path("id").asLong();

        String stranger = signup(unique("nosy"));
        mvc.perform(get("/api/orders/" + orderId).header("Authorization", bearer(stranger)))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/orders/" + orderId).header("Authorization", bearer(admin)))
                .andExpect(status().isCreated());
    }
}
