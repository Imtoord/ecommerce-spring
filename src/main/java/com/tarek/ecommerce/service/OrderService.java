package com.tarek.ecommerce.service;

import com.tarek.ecommerce.dto.response.OrderResponse;
import com.tarek.ecommerce.entity.Cart;
import com.tarek.ecommerce.entity.CartItem;
import com.tarek.ecommerce.entity.Order;
import com.tarek.ecommerce.entity.OrderItem;
import com.tarek.ecommerce.entity.PaymentMethod;
import com.tarek.ecommerce.entity.Product;
import com.tarek.ecommerce.entity.User;
import com.tarek.ecommerce.exception.ApiException;
import com.tarek.ecommerce.repository.CartRepository;
import com.tarek.ecommerce.repository.OrderRepository;
import com.tarek.ecommerce.repository.ProductRepository;
import com.tarek.ecommerce.repository.UserRepository;
import com.tarek.ecommerce.util.ApiFeatures;
import com.tarek.ecommerce.util.PageResult;
import com.tarek.ecommerce.util.Pagination;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository,
                        CartRepository cartRepository,
                        ProductRepository productRepository,
                        UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    /**
     * POST /api/orders - turns the caller's cart into a cash order:
     * copies the items, decrements product quantity, increments sold, empties the cart.
     */
    @Transactional
    public OrderResponse createCashOrder(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.notFound("user not have cart"));
        if (cart.getItems().isEmpty()) {
            throw ApiException.badRequest("cart is empty");
        }

        BigDecimal taxPrice = BigDecimal.ZERO;
        BigDecimal shippingPrice = BigDecimal.ZERO;
        BigDecimal base = cart.getTotalPriceAfterDiscount() != null
                ? cart.getTotalPriceAfterDiscount()
                : cart.getTotalPrice();

        Order order = new Order();
        order.setUser(user);
        order.setTaxPrice(taxPrice);
        order.setShippingPrice(shippingPrice);
        order.setTotalPrice(base.add(taxPrice).add(shippingPrice));
        order.setPaymentMethod(PaymentMethod.cash);

        for (CartItem item : cart.getItems()) {
            Product product = item.getProduct();
            if (product.getQuantity() < item.getQuantity()) {
                throw ApiException.badRequest("Not enough stock for " + product.getTitle());
            }
            order.getCartItems().add(new OrderItem(order, product, item.getQuantity(), product.getPrice(), null));
            product.setQuantity(product.getQuantity() - item.getQuantity());
            product.setSold(product.getSold() + item.getQuantity());
            productRepository.save(product);
        }

        Order saved = orderRepository.save(order);
        cartRepository.delete(cart);
        return OrderResponse.from(saved);
    }

    /** GET /api/orders - the Node filter always narrows to the caller's own orders. */
    @Transactional(readOnly = true)
    public PageResult<OrderResponse> listForUser(Long userId, org.springframework.util.MultiValueMap<String, String> params) {
        ApiFeatures features = new ApiFeatures(ApiFeatures.from(params));
        org.springframework.data.jpa.domain.Specification<Order> specification = features.specification();
        specification = specification.and((root, query, cb) -> cb.equal(root.get("user").get("id"), userId));
        Page<Order> page = orderRepository.findAll(specification, features.pageable());
        return new PageResult<>(page.getContent().stream().map(OrderResponse::from).toList(),
                Pagination.of(page.getTotalElements(), features.page(), features.limit()));
    }

    /** GET /api/orders/{id} - unlike the Node version, another user's order is not readable. */
    @Transactional(readOnly = true)
    public OrderResponse get(Long orderId, Long callerId, boolean admin) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("order not found"));
        if (!admin && !order.getUser().getId().equals(callerId)) {
            throw ApiException.forbidden("This order does not belong to you");
        }
        return OrderResponse.from(order);
    }
}
