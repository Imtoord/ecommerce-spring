package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.CategoryRequest;
import com.tarek.ecommerce.dto.response.CategoryResponse;
import com.tarek.ecommerce.service.CategoryService;
import com.tarek.ecommerce.service.ImageStorageService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final ImageStorageService imageStorage;
    private final ResponseShaper shaper;

    public CategoryController(CategoryService categoryService, ImageStorageService imageStorage,
                              ResponseShaper shaper) {
        this.categoryService = categoryService;
        this.imageStorage = imageStorage;
        this.shaper = shaper;
    }

    /** The Node route protects this listing: a valid token is required. */
    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        PageResult<CategoryResponse> result = categoryService.list(params);
        List<Object> data = shaper.shape(result.content(), new ApiFeatures(ApiFeatures.from(params)).fields());
        return ResponseEntity.ok(Responses.paged(data, result.pagination()));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("Category create successfully", categoryService.create(request, null)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createMultipart(
            @RequestParam String name,
            @RequestParam(required = false) String image,
            @RequestPart(required = false) MultipartFile file) {

        String imageUrl = imageStorage.store(file, "categories", "category", 1000, 1000);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("Category create successfully",
                        categoryService.create(new CategoryRequest(name, image), imageUrl)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(categoryService.get(id)));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id,
                                                      @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(Responses.ok("Category  updated successfully",
                categoryService.update(id, request, null)));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateMultipart(
            @PathVariable Long id,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String image,
            @RequestPart(required = false) MultipartFile file) {

        String imageUrl = imageStorage.store(file, "categories", "category", 1000, 1000);
        return ResponseEntity.ok(Responses.ok("Category  updated successfully",
                categoryService.update(id, new CategoryRequest(name, image), imageUrl)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
