package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Coupon;
import com.sky.takeout.entity.CustomerCoupon;
import com.sky.takeout.mapper.CouponMapper;
import com.sky.takeout.mapper.CustomerCouponMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * The customer side of COUPON and CUSTOMER_COUPON: which coupons are on offer,
 * which ones this customer holds, and claiming one. Redemption happens inside
 * sp_place_order, which is also what flips the row to 'Used'.
 */
@RestController
@RequestMapping("/api/user/coupon")
public class CustomerCouponController {

    private final CouponMapper coupons;
    private final CustomerCouponMapper claims;
    private final JdbcTemplate jdbc;

    public CustomerCouponController(CouponMapper coupons, CustomerCouponMapper claims, JdbcTemplate jdbc) {
        this.coupons = coupons;
        this.claims = claims;
        this.jdbc = jdbc;
    }

    /** Coupons that are valid today and that this customer has not claimed. */
    @GetMapping("/available")
    public ApiResponse<List<Map<String, Object>>> available(
            @RequestAttribute("customerId") Integer customerId) {
        return ApiResponse.ok(jdbc.queryForList(
                "SELECT c.coupon_id, c.coupon_code, c.discount_amount, c.min_spend, "
                        + "       c.start_date, c.end_date "
                        + "  FROM COUPON c "
                        + " WHERE CURDATE() BETWEEN c.start_date AND c.end_date "
                        + "   AND NOT EXISTS (SELECT 1 FROM CUSTOMER_COUPON cc "
                        + "                    WHERE cc.coupon_id = c.coupon_id "
                        + "                      AND cc.customer_id = ?) "
                        + " ORDER BY c.discount_amount DESC", customerId));
    }

    /** Coupons this customer holds, newest claim first. */
    @GetMapping("/mine")
    public ApiResponse<List<Map<String, Object>>> mine(
            @RequestAttribute("customerId") Integer customerId) {
        return ApiResponse.ok(jdbc.queryForList(
                "SELECT cc.coupon_id, c.coupon_code, c.discount_amount, c.min_spend, "
                        + "       c.start_date, c.end_date, cc.status, cc.claimed_time, "
                        + "       cc.used_time, cc.order_id, "
                        + "       (CURDATE() BETWEEN c.start_date AND c.end_date) AS in_window "
                        + "  FROM CUSTOMER_COUPON cc "
                        + "  JOIN COUPON c ON c.coupon_id = cc.coupon_id "
                        + " WHERE cc.customer_id = ? "
                        + " ORDER BY cc.claimed_time DESC", customerId));
    }

    @PostMapping("/{couponId}/claim")
    public ApiResponse<Void> claim(@RequestAttribute("customerId") Integer customerId,
                                   @PathVariable Integer couponId) {
        Coupon coupon = coupons.selectById(couponId);
        if (coupon == null) {
            throw new ApiException("That coupon no longer exists");
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(coupon.getStartDate()) || today.isAfter(coupon.getEndDate())) {
            throw new ApiException("That coupon is not valid today");
        }
        boolean held = claims.selectCount(new LambdaQueryWrapper<CustomerCoupon>()
                .eq(CustomerCoupon::getCustomerId, customerId)
                .eq(CustomerCoupon::getCouponId, couponId)) > 0;
        if (held) {
            throw new ApiException("You have already claimed this coupon");
        }
        CustomerCoupon claim = new CustomerCoupon();
        claim.setCustomerId(customerId);
        claim.setCouponId(couponId);
        claim.setStatus("Unused");
        claim.setClaimedTime(LocalDateTime.now());
        claims.insert(claim);
        return ApiResponse.ok();
    }
}
