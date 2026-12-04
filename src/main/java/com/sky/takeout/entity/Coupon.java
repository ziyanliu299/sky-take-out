package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

/** COUPON relation: a fixed-amount discount with a minimum spend and a
 *  validity window. */
@Data
@TableName("COUPON")
public class Coupon {
    @TableId(value = "coupon_id", type = IdType.AUTO)
    private Integer couponId;
    private String couponCode;
    private BigDecimal discountAmount;
    private BigDecimal minSpend;
    private LocalDate startDate;
    private LocalDate endDate;
}
