package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.CancelledOrder;
import com.sky.takeout.entity.CompletedOrder;
import com.sky.takeout.entity.OrderItem;
import com.sky.takeout.entity.Orders;
import com.sky.takeout.mapper.CancelledOrderMapper;
import com.sky.takeout.mapper.CompletedOrderMapper;
import com.sky.takeout.mapper.OrderItemMapper;
import com.sky.takeout.mapper.OrdersMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** The order queue on the management side. */
@RestController
@RequestMapping("/api/admin/order")
public class AdminOrderController {

    private final OrdersMapper orders;
    private final OrderItemMapper orderItems;
    private final CompletedOrderMapper completed;
    private final CancelledOrderMapper cancelled;
    private final JdbcTemplate jdbc;

    public AdminOrderController(OrdersMapper orders, OrderItemMapper orderItems,
                                CompletedOrderMapper completed, CancelledOrderMapper cancelled,
                                JdbcTemplate jdbc) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.completed = completed;
        this.cancelled = cancelled;
        this.jdbc = jdbc;
    }

    public record Cancellation(String reason) {}

    /** An order plus whichever subclass row the triggers have written for it. */
    public record OrderDetail(Orders order, List<OrderItem> items,
                              CompletedOrder completion, CancelledOrder cancellation) {}

    @GetMapping
    public ApiResponse<List<Orders>> list(@RequestParam(required = false) String status) {
        LambdaQueryWrapper<Orders> query = new LambdaQueryWrapper<Orders>()
                .orderByDesc(Orders::getOrderTime);
        if (status != null && !status.isBlank()) {
            query.eq(Orders::getOrderStatus, status);
        }
        return ApiResponse.ok(orders.selectList(query));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderDetail> detail(@PathVariable Integer orderId) {
        Orders order = orders.selectById(orderId);
        if (order == null) {
            throw new ApiException("That order no longer exists");
        }
        return ApiResponse.ok(new OrderDetail(
                order,
                orderItems.selectList(new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderId).orderByAsc(OrderItem::getItemNo)),
                completed.selectById(orderId),
                cancelled.selectById(orderId)));
    }

    /** A paid order moves from 'Awaiting Acceptance' to 'Accepted', which is
     *  the only status trg_delivery_before_insert will assign a rider to. */
    @PutMapping("/{orderId}/accept")
    public ApiResponse<Orders> accept(@PathVariable Integer orderId) {
        Orders order = orders.selectById(orderId);
        if (order == null) {
            throw new ApiException("That order no longer exists");
        }
        if (!Orders.AWAITING_ACCEPTANCE.equals(order.getOrderStatus())) {
            throw new ApiException("Only orders awaiting acceptance can be accepted. "
                    + "This one is " + order.getOrderStatus() + ".");
        }
        order.setOrderStatus(Orders.ACCEPTED);
        orders.updateById(order);
        return ApiResponse.ok(orders.selectById(orderId));
    }

    @PutMapping("/{orderId}/cancel")
    @Transactional
    public ApiResponse<Orders> cancel(@PathVariable Integer orderId,
                                      @RequestBody(required = false) Cancellation body) {
        Orders order = orders.selectById(orderId);
        if (order == null) {
            throw new ApiException("That order no longer exists");
        }
        String reason = (body == null || body.reason() == null || body.reason().isBlank())
                ? "Cancelled by the shop" : body.reason().trim();

        orders.setCancelReason(reason);
        order.setOrderStatus(Orders.CANCELLED);
        orders.updateById(order);
        return ApiResponse.ok(orders.selectById(orderId));
    }

    /** Counts per order_status plus revenue, straight out of ORDERS. */
    @GetMapping("/statistics")
    public ApiResponse<Map<String, Object>> statistics() {
        List<Map<String, Object>> byStatus = jdbc.queryForList(
                "SELECT order_status, COUNT(*) AS order_count, "
                        + "       COALESCE(SUM(total_amount), 0) AS amount "
                        + "  FROM ORDERS GROUP BY order_status");
        Map<String, Object> totals = jdbc.queryForMap(
                "SELECT COUNT(*) AS total_orders, "
                        + "       COALESCE(SUM(CASE WHEN order_status = 'Completed' "
                        + "                         THEN total_amount END), 0) AS completed_revenue "
                        + "  FROM ORDERS");
        return ApiResponse.ok(Map.of("byStatus", byStatus, "totals", totals));
    }
}
