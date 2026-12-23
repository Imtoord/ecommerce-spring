package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.response.CartResponse;
import com.tarek.ecommerce.entity.Cart;
import com.tarek.ecommerce.entity.CartItem;
import com.tarek.ecommerce.entity.Coupon;
import com.tarek.ecommerce.entity.Product;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.CartRepository;
import com.tarek.ecommerce.repository.ProductRepository;
import com.tarek.ecommerce.repository.UserRepository;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CouponService couponService;

    public CartService(CartRepository cartRepository,
                       ProductRepository productRepository,
                       UserRepository userRepository,
                       CouponService couponService) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.couponService = couponService;
    }

    /**
     * The Node GET /api/addToCarts returns every cart in the database; here the list is
     * always scoped to the caller (admins may pass ?userId= to look at one user's cart).
     */
    @Transactional(readOnly = true)
    public PageResult<CartResponse> list(Long callerId, boolean admin, org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params));
        Long targetUser = callerId;
        String requested = params.getFirst("userId");
        if (admin && requested != null && !requested.isBlank()) {
            targetUser = Long.valueOf(requested);
        }
        Long userFilter = targetUser;
        org.springframework.data.jpa.domain.Specification<Cart> specification = features.specification();
        specification = specification.and((root, query, cb) -> cb.equal(root.get("user").get("id"), userFilter));
        Page<Cart> page = cartRepository.findAll(specification, features.pageable());
        return new PageResult<>(page.getContent().stream().map(CartResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    @Transactional(readOnly = true)
    public CartResponse getForUser(Long userId) {
        return CartResponse.from(cartRepository.findByUserId(userId).orElse(null));
    }

    @Transactional(readOnly = true)
    public CartResponse getById(Long cartId, Long callerId, boolean admin) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> ApiException.notFound("Cart not found"));
        requireOwner(cart, callerId, admin);
        return CartResponse.from(cart);
    }

    @Transactional
    public CartResponse add(Long userId, Long productId, Integer quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product not found"));
        Cart cart = cartRepository.findByUserId(userId).orElseGet(() -> newCart(userId));

        int requested = quantity == null ? 1 : quantity;
        CartItem existing = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst()
                .orElse(null);
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + requested);
        } else {
            cart.getItems().add(new CartItem(cart, product, requested));
        }
        return CartResponse.from(save(cart));
    }

    @Transactional
    public CartResponse updateItem(Long userId, Long itemId, Integer quantity, boolean admin) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.notFound("Cart not found"));
        CartItem item = cart.getItems().stream()
                .filter(entry -> entry.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Cart item not found"));
        item.setQuantity(quantity);
        return CartResponse.from(save(cart));
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long itemId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.notFound("Cart not found"));
        boolean removed = cart.getItems().removeIf(item -> item.getId().equals(itemId));
        if (!removed) {
            throw ApiException.notFound("Cart item not found");
        }
        return CartResponse.from(save(cart));
    }

    @Transactional
    public void clear(Long userId) {
        cartRepository.findByUserId(userId).ifPresent(cartRepository::delete);
    }

    @Transactional
    public CartResponse applyCoupon(Long userId, String couponName) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.notFound("Cart not found"));
        if (cart.getItems().isEmpty()) {
            throw ApiException.badRequest("cart is empty");
        }
        Coupon coupon = couponService.findUsable(couponName);
        cart.setCouponName(coupon.getName());
        recalculate(cart);
        return CartResponse.from(cartRepository.save(cart));
    }

    @Transactional
    public Cart save(Cart cart) {
        recalculate(cart);
        return cartRepository.save(cart);
    }

    private Cart newCart(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Cart cart = new Cart();
        cart.setUser(user);
        return cart;
    }

    /**
     * Same maths as the Node cart pre-save hook: total from the product prices
     * (not the discounted ones), then the coupon percentage off.
     */
    private void recalculate(Cart cart) {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            BigDecimal price = item.getProduct().getPrice();
            total = total.add(price.multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        cart.setTotalPrice(total.setScale(2, RoundingMode.HALF_UP));

        if (cart.getCouponName() != null) {
            Coupon coupon = couponService.findByNameOrNull(cart.getCouponName());
            if (coupon == null || coupon.getExpired().isBefore(java.time.Instant.now())) {
                cart.setCouponName(null);
                cart.setTotalPriceAfterDiscount(null);
                return;
            }
            BigDecimal factor = BigDecimal.ONE.subtract(
                    coupon.getDiscount().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
            cart.setTotalPriceAfterDiscount(total.multiply(factor).setScale(2, RoundingMode.HALF_UP));
        } else {
            cart.setTotalPriceAfterDiscount(null);
        }
    }

    private void requireOwner(Cart cart, Long callerId, boolean admin) {
        if (!admin && !cart.getUser().getId().equals(callerId)) {
            throw ApiException.forbidden("This cart does not belong to you");
        }
    }
}
