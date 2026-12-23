package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.response.OrderResponse;
import com.tarek.ecommerce.security.AuthUser;
import com.tarek.ecommerce.service.OrderService;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.ResponseShaper;
import com.tarek.ecommerce.util.Responses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * The Node repo defines an orders router but never mounts it in routes/index.js,
 * so /api/orders was dead code there. Here it is mounted.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final ResponseShaper shaper;

    public OrderController(OrderService orderService, ResponseShaper shaper) {
        this.orderService = orderService;
        this.shaper = shaper;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal AuthUser principal,
                                                    @RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        PageResult<OrderResponse> result = orderService.listForUser(principal.id(), params);
        List<Object> data = shaper.shape(result.content(), new ApiFeatures(ApiFeatures.from(params)).fields());
        return ResponseEntity.ok(Responses.paged(data, result.pagination()));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@AuthenticationPrincipal AuthUser principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok(orderService.createCashOrder(principal.id())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@AuthenticationPrincipal AuthUser principal,
                                                   @PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok(orderService.get(id, principal.id(), principal.isAdmin())));
    }
}
