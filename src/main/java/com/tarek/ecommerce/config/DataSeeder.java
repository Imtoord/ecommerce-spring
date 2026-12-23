package com.tarek.ecommerce.config;

import com.tarek.ecommerce.entity.*;
import com.tarek.ecommerce.repository.*;
import com.tarek.ecommerce.util.Slugs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Demo data so a fresh clone has something to browse: two users (one admin),
 * categories, subcategories, brands, products, coupons and a review.
 * Runs only when app.seed.enabled is true and the users table is empty.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final CouponRepository couponRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(AppProperties properties,
                      UserRepository userRepository,
                      CategoryRepository categoryRepository,
                      SubCategoryRepository subCategoryRepository,
                      BrandRepository brandRepository,
                      ProductRepository productRepository,
                      ReviewRepository reviewRepository,
                      CouponRepository couponRepository,
                      PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.subCategoryRepository = subCategoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.couponRepository = couponRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.seed().enabled()) {
            log.info("Seed data disabled (app.seed.enabled=false)");
            return;
        }
        if (userRepository.count() > 0) {
            log.info("Database already has data, skipping the demo seed");
            return;
        }

        User admin = user("admin", "admin@shop.test", "Admin@12345", Role.admin, "Site", "Admin");
        User customer = user("tarek", "tarek@shop.test", "Customer@12345", Role.user, "Tarek", "Aziz");

        Category electronics = category("Electronics", "electronics");
        Category fashion = category("Fashion", "fashion");
        Category home = category("Home & Kitchen", "home-kitchen");

        SubCategory laptops = subCategory("Laptops", electronics);
        SubCategory phones = subCategory("Phones", electronics);
        SubCategory shirts = subCategory("Shirts", fashion);
        SubCategory shoes = subCategory("Shoes", fashion);
        SubCategory cookware = subCategory("Cookware", home);

        Brand apple = brand("Apple");
        Brand samsung = brand("Samsung");
        Brand nike = brand("Nike");
        Brand tefal = brand("Tefal");

        Product backpack = product("Fjallraven Foldsack No. 1 Backpack", "A 15 inch laptop backpack with a padded sleeve, a roomy main compartment and a water resistant finish.",
                "109.95", "100.00", 10, 25, electronics, List.of(laptops), null, List.of("Black", "Green"));
        Product shirt = product("Mens Casual Premium Slim Fit T-Shirt", "Slim fitting long sleeve henley in a light weight cotton blend, with a three button placket and a rounded neck.",
                "22.30", "20.00", 20, 30, fashion, List.of(shirts), null, List.of("White", "Navy"));
        Product jacket = product("Mens Cotton Jacket", "A casual cotton jacket with a zip front and two side pockets, warm enough for autumn evenings in the city.",
                "55.99", null, 15, 12, fashion, List.of(shirts), nike, List.of("Khaki", "Black"));
        Product bracelet = product("John Hardy Women's Legends Naga Gold Bracelet", "From the Legends collection, a woven chain bracelet with a hand set gemstone detail in the clasp.",
                "695.00", "649.00", 5, 3, fashion, List.of(shoes), null, List.of("Gold"));
        Product drive = product("Samsung 1TB Portable SSD T7", "Pocket sized solid state drive with USB 3.2 Gen 2 speeds, hardware encryption and a shock resistant metal body.",
                "119.00", "109.00", 25, 41, electronics, List.of(laptops, phones), samsung, List.of("Grey", "Blue"));
        Product pan = product("Tefal 28cm Non Stick Frying Pan", "A 28cm frying pan with a titanium non stick coating, a stay cool handle and a thermo spot that shows when it is ready.",
                "39.50", null, 40, 18, home, List.of(cookware), tefal, List.of("Black"));

        Review review = new Review();
        review.setTitle("Exactly as described");
        review.setRating(5);
        review.setUser(customer);
        review.setProduct(backpack);
        reviewRepository.save(review);
        backpack.setAverageRating(BigDecimal.valueOf(5.00));
        backpack.setReviewCount(1);
        productRepository.save(backpack);

        coupon("SAVE10", BigDecimal.TEN);
        coupon("WELCOME5", BigDecimal.valueOf(5));

        log.info("""

                ================== demo data seeded ==================
                 admin     admin@shop.test / Admin@12345
                 customer  tarek@shop.test / Customer@12345
                 products  {} | categories {} | coupons SAVE10, WELCOME5
                ======================================================""",
                productRepository.count(), categoryRepository.count());
        log.info("Seeded admin id {} and customer id {}", admin.getId(), customer.getId());
    }

    private User user(String username, String email, String password, Role role, String first, String last) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setFirstName(first);
        user.setLastName(last);
        user.setSlug(Slugs.slugify(username));
        user.setProfileImage(properties.host() + "/users/av.png");
        return userRepository.save(user);
    }

    private Category category(String name, String imageSeed) {
        Category category = new Category();
        category.setName(name);
        category.setSlug(Slugs.slugify(name));
        category.setImage("https://picsum.photos/seed/" + imageSeed + "/800/800");
        return categoryRepository.save(category);
    }

    private SubCategory subCategory(String name, Category category) {
        SubCategory subCategory = new SubCategory();
        subCategory.setName(name);
        subCategory.setSlug(Slugs.slugify(name));
        subCategory.setCategory(category);
        return subCategoryRepository.save(subCategory);
    }

    private Brand brand(String name) {
        Brand brand = new Brand();
        brand.setName(name);
        brand.setSlug(Slugs.slugify(name));
        brand.setImage("https://picsum.photos/seed/" + Slugs.slugify(name) + "/400/400");
        return brandRepository.save(brand);
    }

    private Product product(String title, String description, String price, String priceAfterDiscount,
                            int quantity, int sold, Category category, List<SubCategory> subCategories,
                            Brand brand, List<String> colors) {
        Product product = new Product();
        product.setTitle(title);
        product.setSlug(Slugs.slugify(title));
        product.setDescription(description);
        product.setPrice(new BigDecimal(price));
        product.setPriceAfterDiscount(priceAfterDiscount == null ? null : new BigDecimal(priceAfterDiscount));
        product.setQuantity(quantity);
        product.setSold(sold);
        product.setCategory(category);
        product.getSubcategories().addAll(subCategories);
        product.setBrand(brand);
        product.getColors().addAll(colors);
        String seed = Slugs.slugify(title);
        product.setImageCover("https://picsum.photos/seed/" + seed + "/1200/900");
        product.getImages().add("https://picsum.photos/seed/" + seed + "-a/800/700");
        product.getImages().add("https://picsum.photos/seed/" + seed + "-b/800/700");
        return productRepository.save(product);
    }

    private void coupon(String name, BigDecimal discount) {
        Coupon coupon = new Coupon();
        coupon.setName(name);
        coupon.setDiscount(discount);
        coupon.setExpired(Instant.now().plus(365, ChronoUnit.DAYS));
        couponRepository.save(coupon);
    }
}
