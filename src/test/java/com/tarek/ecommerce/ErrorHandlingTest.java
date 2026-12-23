package com.tarek.ecommerce;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ErrorHandlingTest extends ApiTestSupport {

    @Test
    @DisplayName("GET / answers { message: 'hello world' } like the Node app")
    void root() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("hello world"));
    }

    @Test
    @DisplayName("unknown routes answer the Node 404 envelope")
    void unknownRoute() throws Exception {
        mvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.err.statusCode").value(404))
                .andExpect(jsonPath("$.err.message").value("can not found GET => /api/does-not-exist"));
    }

    @Test
    @DisplayName("a malformed JSON body is a 400, not a 500")
    void malformedBody() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.err.status").value("fail"));
    }

    @Test
    @DisplayName("a non-numeric id is a 400")
    void badPathVariable() throws Exception {
        mvc.perform(get("/api/products/not-a-number"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("coupons are readable without a token")
    void couponsArePublic() throws Exception {
        mvc.perform(get("/api/coupons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").isNotEmpty());
    }
}
