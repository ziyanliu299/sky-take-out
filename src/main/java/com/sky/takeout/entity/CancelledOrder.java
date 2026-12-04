package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** CANCELLED_ORDER: the other half of the ORDERS specialization. Rows are
 *  written by trg_orders_after_update, which reads @cancel_reason. */
@Data
@TableName("CANCELLED_ORDER")
public class CancelledOrder {
    @TableId(value = "order_id", type = IdType.INPUT)
    private Integer orderId;
    private String cancellationReason;
}
