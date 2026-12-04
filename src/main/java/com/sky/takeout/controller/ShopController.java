package com.sky.takeout.controller;

import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Shop;
import com.sky.takeout.mapper.ShopMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * The single row of SHOP. is_open gates sp_place_order, and delivery_fee is
 * copied onto every new order, so changing it here only affects future orders.
 */
@RestController
@RequestMapping("/api")
public class ShopController {

    private static final Integer SHOP_ID = 1;

    private final ShopMapper shops;

    public ShopController(ShopMapper shops) {
        this.shops = shops;
    }

    public record ShopSettings(Integer isOpen, BigDecimal deliveryFee) {}

    /** Open to everyone: the customer site shows the shop status before login. */
    @GetMapping("/shop")
    public ApiResponse<Shop> get() {
        Shop shop = shops.selectById(SHOP_ID);
        if (shop == null) {
            throw new ApiException("The shop row is missing. Load dbDML.sql first.");
        }
        return ApiResponse.ok(shop);
    }

    @PutMapping("/admin/shop")
    public ApiResponse<Shop> update(@RequestBody ShopSettings body) {
        Shop shop = shops.selectById(SHOP_ID);
        if (shop == null) {
            throw new ApiException("The shop row is missing. Load dbDML.sql first.");
        }
        if (body.isOpen() != null) {
            if (body.isOpen() != 0 && body.isOpen() != 1) {
                throw new ApiException("The shop status must be 0 (closed) or 1 (open)");
            }
            shop.setIsOpen(body.isOpen());
        }
        if (body.deliveryFee() != null) {
            if (body.deliveryFee().compareTo(BigDecimal.ZERO) < 0) {
                throw new ApiException("The delivery fee cannot be negative");
            }
            shop.setDeliveryFee(body.deliveryFee());
        }
        shops.updateById(shop);
        return ApiResponse.ok(shops.selectById(SHOP_ID));
    }
}
