package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.ProductRequest;
import com.tarek.ecommerce.dto.request.ProductUpdateRequest;
import com.tarek.ecommerce.dto.response.ProductResponse;
import com.tarek.ecommerce.service.ImageStorageService;
import com.tarek.ecommerce.service.ProductService;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.ResponseShaper;
import com.tarek.ecommerce.util.Responses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
public class ProductController {

    private final ProductService productService;
    private final ImageStorageService imageStorage;
    private final ResponseShaper shaper;

    public ProductController(ProductService productService, ImageStorageService imageStorage,
                             ResponseShaper shaper) {
        this.productService = productService;
        this.imageStorage = imageStorage;
        this.shaper = shaper;
    }

    @GetMapping("/api/products")
    public ResponseEntity<Map<String, Object>> list(@RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        return respond(null, params);
    }

    @GetMapping("/api/categories/{categoryId}/products")
    public ResponseEntity<Map<String, Object>> listByCategory(@PathVariable Long categoryId,
                                                              @RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        return respond(categoryId, params);
    }

    @GetMapping("/api/products/search")
    public ResponseEntity<Map<String, Object>> search(@RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(Responses.ok(productService.search(keyword)));
    }

    @GetMapping("/api/products/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(productService.getWithReviews(id)));
    }

    @PostMapping(value = "/api/products", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("Product create successfully", productService.create(request, null, null)));
    }

    /** Multipart create, the way the Node route receives multer fields imageCover and images. */
    @PostMapping(value = "/api/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createMultipart(
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam Integer quantity,
            @RequestParam(required = false) Integer sold,
            @RequestParam BigDecimal price,
            @RequestParam(required = false) BigDecimal priceAfterDiscount,
            @RequestParam(required = false) List<String> colors,
            @RequestParam Long categoryId,
            @RequestParam(required = false) List<Long> subcategoryIds,
            @RequestParam(required = false) Long brandId,
            @RequestPart(required = false) MultipartFile imageCover,
            @RequestPart(required = false) List<MultipartFile> images) {

        String coverUrl = imageStorage.store(imageCover, "products", "products-cover", 2000, 1333);
        List<String> imageUrls = storeAll(images);
        ProductRequest request = new ProductRequest(title, description, quantity, sold, price,
                priceAfterDiscount, colors, coverUrl, imageUrls, categoryId, subcategoryIds, brandId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("Product create successfully", productService.create(request, coverUrl, imageUrls)));
    }

    @PutMapping(value = "/api/products/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id,
                                                      @Valid @RequestBody ProductUpdateRequest request) {
        return ResponseEntity.ok(Responses.ok("Product  updated successfully",
                productService.update(id, request, null, null)));
    }

    @PutMapping(value = "/api/products/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateMultipart(
            @PathVariable Long id,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Integer quantity,
            @RequestParam(required = false) Integer sold,
            @RequestParam(required = false) BigDecimal price,
            @RequestParam(required = false) BigDecimal priceAfterDiscount,
            @RequestParam(required = false) List<String> colors,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) List<Long> subcategoryIds,
            @RequestParam(required = false) Long brandId,
            @RequestPart(required = false) MultipartFile imageCover,
            @RequestPart(required = false) List<MultipartFile> images) {

        String coverUrl = imageStorage.store(imageCover, "products", "products-cover", 2000, 1333);
        List<String> imageUrls = storeAll(images);
        ProductUpdateRequest request = new ProductUpdateRequest(title, description, quantity, sold, price,
                priceAfterDiscount, colors, null, null, categoryId, subcategoryIds, brandId);
        return ResponseEntity.ok(Responses.ok("Product  updated successfully",
                productService.update(id, request, coverUrl, imageUrls)));
    }

    @DeleteMapping("/api/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    private ResponseEntity<Map<String, Object>> respond(Long categoryId, org.springframework.util.MultiValueMap<String, String> params) {
        PageResult<ProductResponse> result = productService.list(categoryId, params);
        List<Object> data = shaper.shape(result.content(), new ApiFeatures(ApiFeatures.from(params)).fields());
        return ResponseEntity.ok(Responses.paged(data, result.pagination()));
    }

    private List<String> storeAll(List<MultipartFile> files) {
        List<String> urls = new ArrayList<>();
        if (files == null) {
            return urls;
        }
        for (MultipartFile file : files) {
            String url = imageStorage.store(file, "products", "products", 800, 700);
            if (url != null) {
                urls.add(url);
            }
        }
        return urls;
    }
}
