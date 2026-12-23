package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.AddressRequest;
import com.tarek.ecommerce.dto.response.AddressResponse;
import com.tarek.ecommerce.security.AuthUser;
import com.tarek.ecommerce.service.AddressService;
import com.tarek.ecommerce.util.Responses;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> add(@AuthenticationPrincipal AuthUser principal,
                                                   @Valid @RequestBody AddressRequest request) {
        List<AddressResponse> addresses = addressService.add(principal.id(), request);
        return ResponseEntity.ok(Map.of("success", true, "message", "Address added successfully",
                "addresses", addresses));
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Map<String, Object>> remove(@AuthenticationPrincipal AuthUser principal,
                                                      @PathVariable Long addressId) {
        addressService.remove(principal.id(), addressId);
        return ResponseEntity.ok(Responses.message("Address removed successfully"));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal AuthUser principal) {
        return ResponseEntity.ok(Map.of("success", true, "addresses", addressService.list(principal.id())));
    }
}
