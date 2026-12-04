package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ORDERS relation (ORDER is reserved in SQL, so the relation is named ORDERS).
 * order_status and payment_status are ENUM columns; the status words come
 * straight from the Phase 3 relational algebra.
 */
@Data
@TableName("ORDERS")
public class Orders {
    @TableId(value = "order_id", type = IdType.AUTO)
    private Integer orderId;
    private String orderNumber;
    private Integer customerId;
    private LocalDateTime orderTime;
    private String orderStatus;
    private String paymentStatus;
    private LocalDateTime paymentTime;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal deliveryFee;
    private BigDecimal totalAmount;
    private String recipientName;
    private String recipientPhone;
    private String recipientAddress;

    /** The six values allowed by the order_status ENUM. */
    public static final String PENDING_PAYMENT = "Pending Payment";
    public static final String AWAITING_ACCEPTANCE = "Awaiting Acceptance";
    public static final String ACCEPTED = "Accepted";
    public static final String OUT_FOR_DELIVERY = "Out for Delivery";
    public static final String COMPLETED = "Completed";
    public static final String CANCELLED = "Cancelled";

    public static final String UNPAID = "Unpaid";
    public static final String PAID = "Paid";
}
