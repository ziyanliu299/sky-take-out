package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Coupon;
import com.sky.takeout.entity.CustomerCoupon;
import com.sky.takeout.mapper.CouponMapper;
import com.sky.takeout.mapper.CustomerCouponMapper;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** CRUD over COUPON: a fixed discount, a minimum spend, and a date window. */
@RestController
@RequestMapping("/api/admin/coupon")
public class CouponController {

    private final CouponMapper coupons;
    private final CustomerCouponMapper claims;

    public CouponController(CouponMapper coupons, CustomerCouponMapper claims) {
        this.coupons = coupons;
        this.claims = claims;
    }

    public record CouponForm(String couponCode, BigDecimal discountAmount, BigDecimal minSpend,
                             LocalDate startDate, LocalDate endDate) {}

    @GetMapping
    public ApiResponse<List<Coupon>> list() {
        return ApiResponse.ok(coupons.selectList(
                new LambdaQueryWrapper<Coupon>().orderByAsc(Coupon::getCouponId)));
    }

    @PostMapping
    public ApiResponse<Coupon> create(@RequestBody CouponForm form) {
        validate(form, null);
        Coupon coupon = new Coupon();
        apply(coupon, form);
        coupons.insert(coupon);
        return ApiResponse.ok(coupon);
    }

    @PutMapping("/{id}")
    public ApiResponse<Coupon> update(@PathVariable Integer id, @RequestBody CouponForm form) {
        Coupon coupon = coupons.selectById(id);
        if (coupon == null) {
            throw new ApiException("That coupon no longer exists");
        }
        validate(form, id);
        apply(coupon, form);
        coupons.updateById(coupon);
        return ApiResponse.ok(coupon);
    }

    /** CUSTOMER_COUPON references COUPON, so claimed coupons cannot be removed. */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Integer id) {
        if (coupons.selectById(id) == null) {
            throw new ApiException("That coupon no longer exists");
        }
        long claimed = claims.selectCount(
                new LambdaQueryWrapper<CustomerCoupon>().eq(CustomerCoupon::getCouponId, id));
        if (claimed > 0) {
            throw new ApiException("This coupon has been claimed by " + claimed
                    + " customer(s) and cannot be deleted.");
        }
        coupons.deleteById(id);
        return ApiResponse.ok();
    }

    private void validate(CouponForm form, Integer excludeId) {
        if (form == null || form.couponCode() == null || form.couponCode().isBlank()) {
            throw new ApiException("The coupon code is required");
        }
        if (form.discountAmount() == null || form.discountAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException("The discount amount must be greater than zero");
        }
        if (form.minSpend() != null && form.minSpend().compareTo(BigDecimal.ZERO) < 0) {
            throw new ApiException("The minimum spend cannot be negative");
        }
        if (form.startDate() == null || form.endDate() == null) {
            throw new ApiException("Both a start date and an end date are required");
        }
        if (form.endDate().isBefore(form.startDate())) {
            throw new ApiException("The end date cannot be before the start date");
        }
        LambdaQueryWrapper<Coupon> query = new LambdaQueryWrapper<Coupon>()
                .eq(Coupon::getCouponCode, form.couponCode().trim());
        if (excludeId != null) {
            query.ne(Coupon::getCouponId, excludeId);
        }
        if (coupons.selectCount(query) > 0) {
            throw new ApiException("That coupon code is already in use");
        }
    }

    private void apply(Coupon coupon, CouponForm form) {
        coupon.setCouponCode(form.couponCode().trim());
        coupon.setDiscountAmount(form.discountAmount());
        coupon.setMinSpend(form.minSpend() == null ? BigDecimal.ZERO : form.minSpend());
        coupon.setStartDate(form.startDate());
        coupon.setEndDate(form.endDate());
    }
}
