package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.CartItem;
import com.sky.takeout.entity.Dish;
import com.sky.takeout.entity.SetMeal;
import com.sky.takeout.mapper.CartItemMapper;
import com.sky.takeout.mapper.DishMapper;
import com.sky.takeout.mapper.SetMealMapper;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * CART_ITEM for the signed-in customer. The subtotal is not recomputed in
 * Java: it comes from fn_cart_subtotal, the function defined in dbDDL.sql,
 * which is the same value sp_place_order uses at checkout.
 */
@RestController
@RequestMapping("/api/user/cart")
public class CartController {

    private final CartItemMapper cartItems;
    private final DishMapper dishes;
    private final SetMealMapper setMeals;

    public CartController(CartItemMapper cartItems, DishMapper dishes, SetMealMapper setMeals) {
        this.cartItems = cartItems;
        this.dishes = dishes;
        this.setMeals = setMeals;
    }

    public record AddToCart(Integer dishId, Integer setmealId, Integer quantity) {}

    public record QuantityChange(Integer quantity) {}

    public record CartLine(Integer cartItemId, String itemType, Integer itemId, String itemName,
                           String imageUrl, BigDecimal unitPrice, Integer quantity, BigDecimal lineTotal) {}

    public record CartView(List<CartLine> lines, BigDecimal subtotal) {}

    @GetMapping
    public ApiResponse<CartView> view(@RequestAttribute("customerId") Integer customerId) {
        return ApiResponse.ok(buildView(customerId));
    }

    @PostMapping
    public ApiResponse<CartView> add(@RequestAttribute("customerId") Integer customerId,
                                     @RequestBody AddToCart body) {
        if (body == null || (body.dishId() == null) == (body.setmealId() == null)) {
            throw new ApiException("Add exactly one dish or one set meal at a time");
        }
        int quantity = body.quantity() == null ? 1 : body.quantity();
        if (quantity < 1) {
            throw new ApiException("The quantity must be at least 1");
        }

        BigDecimal price;
        if (body.dishId() != null) {
            Dish dish = dishes.selectById(body.dishId());
            if (dish == null) {
                throw new ApiException("That dish no longer exists");
            }
            if (dish.getStatus() == 0) {
                throw new ApiException(dish.getDishName() + " is not available right now");
            }
            price = dish.getPrice();
        } else {
            SetMeal setMeal = setMeals.selectById(body.setmealId());
            if (setMeal == null) {
                throw new ApiException("That set meal no longer exists");
            }
            if (setMeal.getStatus() == 0) {
                throw new ApiException(setMeal.getSetmealName() + " is not available right now");
            }
            price = setMeal.getPrice();
        }

        CartItem existing = findLine(customerId, body.dishId(), body.setmealId());
        if (existing == null) {
            CartItem line = new CartItem();
            line.setCustomerId(customerId);
            line.setDishId(body.dishId());
            line.setSetmealId(body.setmealId());
            line.setQuantity(quantity);
            line.setUnitPrice(price);
            cartItems.insert(line);
        } else {
            existing.setQuantity(existing.getQuantity() + quantity);
            cartItems.updateById(existing);
        }
        return ApiResponse.ok(buildView(customerId));
    }

    @PutMapping("/{cartItemId}")
    public ApiResponse<CartView> setQuantity(@RequestAttribute("customerId") Integer customerId,
                                             @PathVariable Integer cartItemId,
                                             @RequestBody QuantityChange body) {
        CartItem line = owned(customerId, cartItemId);
        if (body == null || body.quantity() == null) {
            throw new ApiException("A quantity is required");
        }
        if (body.quantity() < 1) {
            cartItems.deleteById(cartItemId);
        } else {
            line.setQuantity(body.quantity());
            cartItems.updateById(line);
        }
        return ApiResponse.ok(buildView(customerId));
    }

    @DeleteMapping("/{cartItemId}")
    public ApiResponse<CartView> remove(@RequestAttribute("customerId") Integer customerId,
                                        @PathVariable Integer cartItemId) {
        owned(customerId, cartItemId);
        cartItems.deleteById(cartItemId);
        return ApiResponse.ok(buildView(customerId));
    }

    @DeleteMapping
    public ApiResponse<CartView> clear(@RequestAttribute("customerId") Integer customerId) {
        cartItems.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getCustomerId, customerId));
        return ApiResponse.ok(buildView(customerId));
    }

    private CartItem owned(Integer customerId, Integer cartItemId) {
        CartItem line = cartItems.selectById(cartItemId);
        if (line == null || !line.getCustomerId().equals(customerId)) {
            throw new ApiException("That item is not in your cart");
        }
        return line;
    }

    private CartItem findLine(Integer customerId, Integer dishId, Integer setmealId) {
        LambdaQueryWrapper<CartItem> query = new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getCustomerId, customerId);
        if (dishId != null) {
            query.eq(CartItem::getDishId, dishId);
        } else {
            query.eq(CartItem::getSetmealId, setmealId);
        }
        return cartItems.selectOne(query);
    }

    private CartView buildView(Integer customerId) {
        List<CartLine> lines = new ArrayList<>();
        for (CartItem item : cartItems.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getCustomerId, customerId).orderByAsc(CartItem::getCartItemId))) {
            String type;
            Integer itemId;
            String name;
            String image;
            if (item.getDishId() != null) {
                Dish dish = dishes.selectById(item.getDishId());
                type = "Dish";
                itemId = item.getDishId();
                name = dish == null ? "(removed)" : dish.getDishName();
                image = dish == null ? null : dish.getImageUrl();
            } else {
                SetMeal setMeal = setMeals.selectById(item.getSetmealId());
                type = "Set Meal";
                itemId = item.getSetmealId();
                name = setMeal == null ? "(removed)" : setMeal.getSetmealName();
                image = setMeal == null ? null : setMeal.getImageUrl();
            }
            lines.add(new CartLine(item.getCartItemId(), type, itemId, name, image,
                    item.getUnitPrice(), item.getQuantity(),
                    item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))));
        }
        BigDecimal subtotal = cartItems.cartSubtotal(customerId);
        return new CartView(lines, subtotal == null ? BigDecimal.ZERO : subtotal);
    }
}
