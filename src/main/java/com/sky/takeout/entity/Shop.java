package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

/** Single-row SHOP relation: open/closed flag and the current delivery fee. */
@Data
@TableName("SHOP")
public class Shop {
    @TableId(value = "shop_id", type = IdType.INPUT)
    private Integer shopId;
    private Integer isOpen;
    private BigDecimal deliveryFee;
}
