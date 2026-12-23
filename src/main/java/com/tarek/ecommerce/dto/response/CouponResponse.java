package com.tarek.ecommerce.dto.response;

import com.tarek.ecommerce.entity.Coupon;

import java.math.BigDecimal;
import java.time.Instant;

public record CouponResponse(Long id, String name, Instant expired, BigDecimal discount) {

    public static CouponResponse from(Coupon coupon) {
        return new CouponResponse(coupon.getId(), coupon.getName(), coupon.getExpired(), coupon.getDiscount());
    }
}
