package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Address;
import com.sky.takeout.entity.OrderItem;
import com.sky.takeout.entity.Orders;
import com.sky.takeout.mapper.AddressMapper;
import com.sky.takeout.mapper.OrderItemMapper;
import com.sky.takeout.mapper.OrdersMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The customer's orders.
 *
 * Checkout is deliberately thin here: it hands the customer, the address and
 * the optional coupon to sp_place_order and lets the procedure run the whole
 * thing as one transaction. Every rule it enforces -- shop closed, empty cart,
 * address not yours, coupon not valid, minimum spend not met -- comes back as
 * a SIGNAL that the global exception handler turns into a readable message.
 */
@RestController
@RequestMapping("/api/user/order")
public class OrderController {

    private final OrdersMapper orders;
    private final OrderItemMapper orderItems;
    private final AddressMapper addresses;

    public OrderController(OrdersMapper orders, OrderItemMapper orderItems, AddressMapper addresses) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.addresses = addresses;
    }

    public record Checkout(Integer addressId, Integer couponId) {}

    public record Cancellation(String reason) {}

    public record OrderView(Orders order, List<OrderItem> items) {}

    @PostMapping
    public ApiResponse<OrderView> place(@RequestAttribute("customerId") Integer customerId,
                                        @RequestBody Checkout body) {
        if (body == null || body.addressId() == null) {
            throw new ApiException("Choose a delivery address");
        }
        Address address = addresses.selectById(body.addressId());
        if (address == null || !address.getCustomerId().equals(customerId)) {
            throw new ApiException("That address is not in your address book");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("customerId", customerId);
        params.put("addressId", body.addressId());
        params.put("couponId", body.couponId());
        params.put("orderId", null);
        orders.placeOrder(params);

        Object orderId = params.get("orderId");
        if (orderId == null) {
            throw new ApiException("The order could not be created");
        }
        return ApiResponse.ok(detailOf(customerId, ((Number) orderId).intValue()));
    }

    /**
     * Simulated payment. The chk_orders_payment CHECK constraint requires
     * payment_time to be set whenever payment_status is 'Paid', so both
     * columns move together.
     */
    @PutMapping("/{orderId}/pay")
    public ApiResponse<OrderView> pay(@RequestAttribute("customerId") Integer customerId,
                                      @PathVariable Integer orderId) {
        Orders order = owned(customerId, orderId);
        if (!Orders.PENDING_PAYMENT.equals(order.getOrderStatus())) {
            throw new ApiException("This order is not awaiting payment (it is " + order.getOrderStatus() + ")");
        }
        order.setPaymentStatus(Orders.PAID);
        order.setPaymentTime(LocalDateTime.now());
        order.setOrderStatus(Orders.AWAITING_ACCEPTANCE);
        orders.updateById(order);
        return ApiResponse.ok(detailOf(customerId, orderId));
    }

    /**
     * The reason travels to CANCELLED_ORDER through the @cancel_reason session
     * variable that trg_orders_after_update reads, so both statements have to
     * share one connection -- hence @Transactional.
     */
    @PutMapping("/{orderId}/cancel")
    @Transactional
    public ApiResponse<OrderView> cancel(@RequestAttribute("customerId") Integer customerId,
                                         @PathVariable Integer orderId,
                                         @RequestBody(required = false) Cancellation body) {
        Orders order = owned(customerId, orderId);
        if (!Orders.PENDING_PAYMENT.equals(order.getOrderStatus())
                && !Orders.AWAITING_ACCEPTANCE.equals(order.getOrderStatus())) {
            throw new ApiException("An order can only be cancelled before the shop accepts it. "
                    + "This one is " + order.getOrderStatus() + ".");
        }
        String reason = (body == null || body.reason() == null || body.reason().isBlank())
                ? "Cancelled by the customer" : body.reason().trim();

        orders.setCancelReason(reason);
        order.setOrderStatus(Orders.CANCELLED);
        orders.updateById(order);
        return ApiResponse.ok(detailOf(customerId, orderId));
    }

    @GetMapping
    public ApiResponse<List<OrderView>> list(@RequestAttribute("customerId") Integer customerId) {
        return ApiResponse.ok(orders.selectList(new LambdaQueryWrapper<Orders>()
                        .eq(Orders::getCustomerId, customerId)
                        .orderByDesc(Orders::getOrderTime))
                .stream()
                .map(order -> new OrderView(order, itemsOf(order.getOrderId())))
                .toList());
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderView> detail(@RequestAttribute("customerId") Integer customerId,
                                         @PathVariable Integer orderId) {
        return ApiResponse.ok(detailOf(customerId, orderId));
    }

    private OrderView detailOf(Integer customerId, Integer orderId) {
        return new OrderView(owned(customerId, orderId), itemsOf(orderId));
    }

    private List<OrderItem> itemsOf(Integer orderId) {
        return orderItems.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId).orderByAsc(OrderItem::getItemNo));
    }

    private Orders owned(Integer customerId, Integer orderId) {
        Orders order = orders.selectById(orderId);
        if (order == null || !order.getCustomerId().equals(customerId)) {
            throw new ApiException("That order is not one of yours");
        }
        return order;
    }
}
