package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

/**
 * ORDER_ITEM, a weak entity of ORDERS with primary key (order_id, item_no).
 * item_name, item_image and unit_price are snapshots taken at checkout, so an
 * order keeps its history even after the menu changes.
 */
@Data
@TableName("ORDER_ITEM")
public class OrderItem {
    @TableId(value = "order_id", type = IdType.INPUT)
    private Integer orderId;
    private Integer itemNo;
    private Integer dishId;
    private Integer setmealId;
    private String itemName;
    private String itemImage;
    private BigDecimal unitPrice;
    private Integer quantity;
}
