package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/** COMPLETED_ORDER: one half of the disjoint specialization of ORDERS.
 *  Rows are written by trg_orders_after_update, never by the application. */
@Data
@TableName("COMPLETED_ORDER")
public class CompletedOrder {
    @TableId(value = "order_id", type = IdType.INPUT)
    private Integer orderId;
    private LocalDateTime completionTime;
}
