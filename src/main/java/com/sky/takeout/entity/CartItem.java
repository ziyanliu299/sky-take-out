package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

/** CART_ITEM relation. Exactly one of dish_id / setmeal_id is set, which the
 *  chk_cart_one_item CHECK constraint enforces. unit_price is frozen on add. */
@Data
@TableName("CART_ITEM")
public class CartItem {
    @TableId(value = "cart_item_id", type = IdType.AUTO)
    private Integer cartItemId;
    private Integer customerId;
    private Integer dishId;
    private Integer setmealId;
    private Integer quantity;
    private BigDecimal unitPrice;
}
