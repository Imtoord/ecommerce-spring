package com.tarek.ecommerce.controller;

import com.tarek.ecommerce.dto.request.SubCategoryRequest;
import com.tarek.ecommerce.dto.response.SubCategoryResponse;
import com.tarek.ecommerce.service.SubCategoryService;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.ResponseShaper;
import com.tarek.ecommerce.util.Responses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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

/** Mounted twice: /api/subcategories and the nested /api/categories/{categoryId}/subcategories. */
@RestController
public class SubCategoryController {

    private final SubCategoryService subCategoryService;
    private final ResponseShaper shaper;

    public SubCategoryController(SubCategoryService subCategoryService, ResponseShaper shaper) {
        this.subCategoryService = subCategoryService;
        this.shaper = shaper;
    }

    @GetMapping("/api/subcategories")
    public ResponseEntity<Map<String, Object>> list(@RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        return respond(null, params);
    }

    @GetMapping("/api/categories/{categoryId}/subcategories")
    public ResponseEntity<Map<String, Object>> listNested(@PathVariable Long categoryId,
                                                          @RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        return respond(categoryId, params);
    }

    @PostMapping("/api/subcategories")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody SubCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("SubCategory create successfully", subCategoryService.create(null, request)));
    }

    @PostMapping("/api/categories/{categoryId}/subcategories")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createNested(@PathVariable Long categoryId,
                                                            @Valid @RequestBody SubCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Responses.ok("SubCategory create successfully", subCategoryService.create(categoryId, request)));
    }

    @GetMapping("/api/subcategories/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Responses.ok(subCategoryService.get(id)));
    }

    @PutMapping("/api/subcategories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id,
                                                      @Valid @RequestBody SubCategoryRequest request) {
        return ResponseEntity.ok(Responses.ok("SubCategory  updated successfully",
                subCategoryService.update(id, request)));
    }

    @DeleteMapping("/api/subcategories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        subCategoryService.delete(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    private ResponseEntity<Map<String, Object>> respond(Long categoryId, org.springframework.util.MultiValueMap<String, String> params) {
        PageResult<SubCategoryResponse> result = subCategoryService.list(categoryId, params);
        List<Object> data = shaper.shape(result.content(), new ApiFeatures(ApiFeatures.from(params)).fields());
        return ResponseEntity.ok(Responses.paged(data, result.pagination()));
    }
}
