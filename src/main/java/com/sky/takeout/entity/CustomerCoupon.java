package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * CUSTOMER_COUPON, the weak entity between CUSTOMER and COUPON.
 * status is the ENUM 'Unused' / 'Used'; order_id records USED_ON.
 * Primary key is (customer_id, coupon_id).
 */
@Data
@TableName("CUSTOMER_COUPON")
public class CustomerCoupon {
    @TableId(value = "customer_id", type = IdType.INPUT)
    private Integer customerId;
    private Integer couponId;
    private String status;
    private LocalDateTime claimedTime;
    private LocalDateTime usedTime;
    private Integer orderId;
}
