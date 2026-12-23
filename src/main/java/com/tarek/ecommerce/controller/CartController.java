package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.AddToCartRequest;
import com.tarek.ecommerce.dto.request.ApplyCouponRequest;
import com.tarek.ecommerce.dto.request.UpdateCartItemRequest;
import com.tarek.ecommerce.dto.response.CartResponse;
import com.tarek.ecommerce.security.AuthUser;
import com.tarek.ecommerce.service.CartService;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.ResponseShaper;
import com.tarek.ecommerce.util.Responses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** The Node app mounts the cart router at /api/addToCarts (and nests it under /api/users/{userId}/cart). */
@RestController
public class CartController {

    private final CartService cartService;
    private final ResponseShaper shaper;

    public CartController(CartService cartService, ResponseShaper shaper) {
        this.cartService = cartService;
        this.shaper = shaper;
    }

    @GetMapping("/api/addToCarts")
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal AuthUser principal,
                                                    @RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        PageResult<CartResponse> result = cartService.list(principal.id(), principal.isAdmin(), params);
        List<Object> data = shaper.shape(result.content(), new ApiFeatures(ApiFeatures.from(params)).fields());
        return ResponseEntity.ok(Responses.paged(data, result.pagination()));
    }

    @GetMapping("/api/users/{userId}/cart")
    public ResponseEntity<Map<String, Object>> forUser(@AuthenticationPrincipal AuthUser principal,
                                                       @PathVariable Long userId) {
        if (!principal.isAdmin() && !principal.id().equals(userId)) {
            throw com.tarek.ecommerce.exception.ApiException.forbidden("This cart does not belong to you");
        }
        return ResponseEntity.ok(Responses.ok(cartService.getForUser(userId)));
    }

    @PostMapping("/api/addToCarts")
    public ResponseEntity<Map<String, Object>> add(@AuthenticationPrincipal AuthUser principal,
                                                   @Valid @RequestBody AddToCartRequest request) {
        CartResponse cart = cartService.add(principal.id(), request.productId(), request.quantity());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("Product added to cart successfully", cart));
    }

    @DeleteMapping("/api/addToCarts")
    public ResponseEntity<Map<String, Object>> clear(@AuthenticationPrincipal AuthUser principal) {
        cartService.clear(principal.id());
        return ResponseEntity.ok(Responses.message("Cart cleared successfully"));
    }

    @GetMapping("/api/addToCarts/{id}")
    public ResponseEntity<Map<String, Object>> get(@AuthenticationPrincipal AuthUser principal,
                                                   @PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok(cartService.getById(id, principal.id(), principal.isAdmin())));
    }

    /** Updates one cart item's quantity - the Node PUT /api/addToCarts/:id with { quantity }. */
    @PutMapping("/api/addToCarts/{id}")
    public ResponseEntity<Map<String, Object>> updateItem(@AuthenticationPrincipal AuthUser principal,
                                                          @PathVariable Long id,
                                                          @Valid @RequestBody UpdateCartItemRequest request) {
        CartResponse cart = cartService.updateItem(principal.id(), id, request.quantity(), principal.isAdmin());
        return ResponseEntity.ok(Responses.ok("Cart  updated successfully", cart));
    }

    @DeleteMapping("/api/addToCarts/{id}")
    public ResponseEntity<Map<String, Object>> removeItem(@AuthenticationPrincipal AuthUser principal,
                                                          @PathVariable Long id) {
        CartResponse cart = cartService.removeItem(principal.id(), id);
        return ResponseEntity.ok(Responses.ok("Cart  deleted successfully", cart));
    }

    /** README-documented in the Node repo but missing from its router: apply a coupon to the cart. */
    @PutMapping("/api/addToCarts/applycoupon")
    public ResponseEntity<Map<String, Object>> applyCoupon(@AuthenticationPrincipal AuthUser principal,
                                                           @Valid @RequestBody ApplyCouponRequest request) {
        CartResponse cart = cartService.applyCoupon(principal.id(), request.coupon());
        return ResponseEntity.ok(Responses.ok("Coupon applied successfully", cart));
    }
}
