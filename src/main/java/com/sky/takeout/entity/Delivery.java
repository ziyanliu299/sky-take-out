package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/** DELIVERY relation. delivery_status is an ENUM; changing it drives the
 *  order status through trg_delivery_after_update. */
@Data
@TableName("DELIVERY")
public class Delivery {
    @TableId(value = "delivery_id", type = IdType.AUTO)
    private Integer deliveryId;
    private Integer orderId;
    private Integer riderId;
    private Integer employeeId;
    private LocalDateTime assignedTime;
    private String deliveryStatus;

    public static final String RIDER_ASSIGNED = "Rider Assigned";
    public static final String ON_THE_WAY = "On the Way";
    public static final String DELIVERED = "Delivered";
}
