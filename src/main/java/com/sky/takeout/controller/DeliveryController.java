package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Delivery;
import com.sky.takeout.mapper.DeliveryMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Rider assignment and delivery progress.
 *
 * The application does very little here on purpose. Inserting a DELIVERY row
 * is checked by trg_delivery_before_insert (the rider must be available and
 * the order must be Accepted) and trg_delivery_after_insert marks the rider
 * busy. Moving delivery_status to 'On the Way' or 'Delivered' lets
 * trg_delivery_after_update push the order to 'Out for Delivery' or
 * 'Completed' and free the rider -- which is what in turn writes the
 * COMPLETED_ORDER row.
 */
@RestController
@RequestMapping("/api/admin/delivery")
public class DeliveryController {

    private final DeliveryMapper deliveries;
    private final JdbcTemplate jdbc;

    public DeliveryController(DeliveryMapper deliveries, JdbcTemplate jdbc) {
        this.deliveries = deliveries;
        this.jdbc = jdbc;
    }

    public record Assignment(Integer orderId, Integer riderId) {}

    /** Reads v_active_deliveries, the view defined in dbDDL.sql. */
    @GetMapping("/active")
    public ApiResponse<List<Map<String, Object>>> active() {
        return ApiResponse.ok(jdbc.queryForList(
                "SELECT delivery_id, order_id, order_number, order_status, rider_name, "
                        + "       rider_phone, delivery_status, assigned_time, recipient_address "
                        + "  FROM v_active_deliveries ORDER BY assigned_time DESC"));
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> all() {
        return ApiResponse.ok(jdbc.queryForList(
                "SELECT d.delivery_id, d.order_id, o.order_number, o.order_status, "
                        + "       d.rider_id, r.rider_name, d.employee_id, e.name AS employee_name, "
                        + "       d.assigned_time, d.delivery_status "
                        + "  FROM DELIVERY d "
                        + "  JOIN ORDERS o   ON o.order_id = d.order_id "
                        + "  JOIN RIDER r    ON r.rider_id = d.rider_id "
                        + "  JOIN EMPLOYEE e ON e.employee_id = d.employee_id "
                        + " ORDER BY d.assigned_time DESC"));
    }

    @PostMapping
    public ApiResponse<Delivery> assign(@RequestAttribute("employeeId") Integer employeeId,
                                        @RequestBody Assignment body) {
        if (body == null || body.orderId() == null || body.riderId() == null) {
            throw new ApiException("Both an order and a rider are required");
        }
        if (deliveries.selectCount(new LambdaQueryWrapper<Delivery>()
                .eq(Delivery::getOrderId, body.orderId())) > 0) {
            throw new ApiException("This order already has a rider assigned");
        }
        Delivery delivery = new Delivery();
        delivery.setOrderId(body.orderId());
        delivery.setRiderId(body.riderId());
        delivery.setEmployeeId(employeeId);
        delivery.setAssignedTime(LocalDateTime.now());
        delivery.setDeliveryStatus(Delivery.RIDER_ASSIGNED);
        deliveries.insert(delivery);
        return ApiResponse.ok(deliveries.selectById(delivery.getDeliveryId()));
    }

    @PutMapping("/{deliveryId}/pickup")
    public ApiResponse<Delivery> pickup(@PathVariable Integer deliveryId) {
        return ApiResponse.ok(advance(deliveryId, Delivery.RIDER_ASSIGNED, Delivery.ON_THE_WAY));
    }

    @PutMapping("/{deliveryId}/deliver")
    public ApiResponse<Delivery> deliver(@PathVariable Integer deliveryId) {
        return ApiResponse.ok(advance(deliveryId, Delivery.ON_THE_WAY, Delivery.DELIVERED));
    }

    private Delivery advance(Integer deliveryId, String expected, String next) {
        Delivery delivery = deliveries.selectById(deliveryId);
        if (delivery == null) {
            throw new ApiException("That delivery no longer exists");
        }
        if (!expected.equals(delivery.getDeliveryStatus())) {
            throw new ApiException("This delivery is '" + delivery.getDeliveryStatus()
                    + "', so it cannot move to '" + next + "'");
        }
        delivery.setDeliveryStatus(next);
        deliveries.updateById(delivery);
        return deliveries.selectById(deliveryId);
    }
}
