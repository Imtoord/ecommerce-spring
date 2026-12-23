package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.request.ProductRequest;
import com.tarek.ecommerce.dto.request.ProductUpdateRequest;
import com.tarek.ecommerce.dto.response.ProductResponse;
import com.tarek.ecommerce.dto.response.ReviewResponse;
import com.tarek.ecommerce.entity.Brand;
import com.tarek.ecommerce.entity.Category;
import com.tarek.ecommerce.entity.Product;
import com.tarek.ecommerce.entity.SubCategory;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.BrandRepository;
import com.tarek.ecommerce.repository.CategoryRepository;
import com.tarek.ecommerce.repository.ProductRepository;
import com.tarek.ecommerce.repository.ReviewRepository;
import com.tarek.ecommerce.repository.SubCategoryRepository;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import com.tarek.ecommerce.util.Slugs;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final BrandRepository brandRepository;
    private final ReviewRepository reviewRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          SubCategoryRepository subCategoryRepository,
                          BrandRepository brandRepository,
                          ReviewRepository reviewRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.subCategoryRepository = subCategoryRepository;
        this.brandRepository = brandRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<ProductResponse> list(Long categoryId, org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params));
        Specification<Product> specification = features.specification();
        if (categoryId != null) {
            specification = specification.and(
                    (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        }
        Page<Product> page = productRepository.findAll(specification, features.pageable());
        return new PageResult<>(page.getContent().stream().map(ProductResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            throw ApiException.badRequest("keyword is required");
        }
        return productRepository.search(keyword).stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getWithReviews(Long id) {
        Product product = find(id);
        List<ReviewResponse> reviews = reviewRepository.findAll(
                        (root, query, cb) -> cb.equal(root.get("product").get("id"), id))
                .stream().map(ReviewResponse::from).toList();
        return ProductResponse.from(product, reviews);
    }

    @Transactional
    public ProductResponse create(ProductRequest request, String imageCoverUrl, List<String> imageUrls) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> ApiException.notFound("category not found"));
        if (productRepository.existsByTitle(request.title())) {
            throw ApiException.badRequest("Product already exists");
        }
        validatePrice(request.price(), request.priceAfterDiscount());

        Product product = new Product();
        product.setTitle(request.title());
        product.setSlug(Slugs.slugify(request.title()));
        product.setDescription(request.description());
        product.setQuantity(request.quantity());
        product.setSold(request.sold() == null ? 0 : request.sold());
        product.setPrice(request.price());
        product.setPriceAfterDiscount(request.priceAfterDiscount());
        product.setImageCover(imageCoverUrl != null ? imageCoverUrl : request.imageCover());
        product.setImages(imageUrls != null && !imageUrls.isEmpty()
                ? imageUrls
                : (request.images() == null ? new ArrayList<>() : request.images()));
        product.setColors(request.colors() == null ? new LinkedHashSet<>() : new LinkedHashSet<>(request.colors()));
        product.setCategory(category);
        product.setSubcategories(resolveSubCategories(request.subcategoryIds(), category));
        product.setBrand(resolveBrand(request.brandId()));

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductUpdateRequest request, String imageCoverUrl, List<String> imageUrls) {
        Product product = find(id);

        if (request.title() != null && !request.title().isBlank() && !request.title().equals(product.getTitle())) {
            if (productRepository.existsByTitle(request.title())) {
                throw ApiException.badRequest("Product already exists");
            }
            product.setTitle(request.title());
            product.setSlug(Slugs.slugify(request.title()));
        }
        if (request.description() != null) {
            product.setDescription(request.description());
        }
        if (request.quantity() != null) {
            product.setQuantity(request.quantity());
        }
        if (request.sold() != null) {
            product.setSold(request.sold());
        }
        BigDecimal price = request.price() != null ? request.price() : product.getPrice();
        BigDecimal afterDiscount = request.priceAfterDiscount() != null
                ? request.priceAfterDiscount()
                : product.getPriceAfterDiscount();
        validatePrice(price, afterDiscount);
        product.setPrice(price);
        product.setPriceAfterDiscount(afterDiscount);

        if (request.colors() != null) {
            product.setColors(new LinkedHashSet<>(request.colors()));
        }
        if (imageCoverUrl != null) {
            product.setImageCover(imageCoverUrl);
        } else if (request.imageCover() != null) {
            product.setImageCover(request.imageCover());
        }
        if (imageUrls != null && !imageUrls.isEmpty()) {
            product.setImages(imageUrls);
        } else if (request.images() != null) {
            product.setImages(request.images());
        }
        if (request.categoryId() != null && !request.categoryId().equals(product.getCategory().getId())) {
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> ApiException.notFound("category not found"));
            product.setCategory(category);
            if (request.subcategoryIds() == null) {
                // the old subcategories belong to the old category
                product.setSubcategories(new LinkedHashSet<>());
            }
        }
        if (request.subcategoryIds() != null) {
            product.setSubcategories(resolveSubCategories(request.subcategoryIds(), product.getCategory()));
        }
        if (request.brandId() != null) {
            product.setBrand(resolveBrand(request.brandId()));
        }

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        productRepository.delete(find(id));
    }

    public Product find(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product not found"));
    }

    private void validatePrice(BigDecimal price, BigDecimal priceAfterDiscount) {
        if (priceAfterDiscount != null && price != null && priceAfterDiscount.compareTo(price) >= 0) {
            throw ApiException.badRequest("priceAfterDiscount must be less than price");
        }
    }

    /** Same rule as the Node productSchema pre-save hook: every subcategory must belong to the product's category. */
    private Set<SubCategory> resolveSubCategories(List<Long> ids, Category category) {
        Set<SubCategory> result = new LinkedHashSet<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        for (Long id : ids) {
            SubCategory subCategory = subCategoryRepository.findById(id)
                    .orElseThrow(() -> ApiException.notFound("subCategories not found"));
            if (!subCategory.getCategory().getId().equals(category.getId())) {
                throw ApiException.notFound("subCategories not belong to this category ");
            }
            result.add(subCategory);
        }
        return result;
    }

    private Brand resolveBrand(Long brandId) {
        if (brandId == null) {
            return null;
        }
        return brandRepository.findById(brandId)
                .orElseThrow(() -> ApiException.notFound("brand not found"));
    }
}
