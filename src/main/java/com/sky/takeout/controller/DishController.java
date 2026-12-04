package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.CartItem;
import com.sky.takeout.entity.Dish;
import com.sky.takeout.entity.SetmealDish;
import com.sky.takeout.mapper.CartItemMapper;
import com.sky.takeout.mapper.CategoryMapper;
import com.sky.takeout.mapper.DishMapper;
import com.sky.takeout.mapper.SetmealDishMapper;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/** CRUD over DISH. */
@RestController
@RequestMapping("/api/admin/dish")
public class DishController {

    private final DishMapper dishes;
    private final CategoryMapper categories;
    private final SetmealDishMapper setmealDishes;
    private final CartItemMapper cartItems;

    public DishController(DishMapper dishes, CategoryMapper categories,
                          SetmealDishMapper setmealDishes, CartItemMapper cartItems) {
        this.dishes = dishes;
        this.categories = categories;
        this.setmealDishes = setmealDishes;
        this.cartItems = cartItems;
    }

    public record DishForm(String dishName, BigDecimal price, String imageUrl,
                           Integer status, Integer categoryId) {}

    @GetMapping
    public ApiResponse<List<Dish>> list(@RequestParam(required = false) String name,
                                        @RequestParam(required = false) Integer categoryId) {
        LambdaQueryWrapper<Dish> query = new LambdaQueryWrapper<Dish>().orderByAsc(Dish::getDishId);
        if (name != null && !name.isBlank()) {
            query.like(Dish::getDishName, name.trim());
        }
        if (categoryId != null) {
            query.eq(Dish::getCategoryId, categoryId);
        }
        return ApiResponse.ok(dishes.selectList(query));
    }

    @PostMapping
    public ApiResponse<Dish> create(@RequestBody DishForm form) {
        validate(form);
        Dish dish = new Dish();
        apply(dish, form);
        dishes.insert(dish);
        return ApiResponse.ok(dish);
    }

    @PutMapping("/{id}")
    public ApiResponse<Dish> update(@PathVariable Integer id, @RequestBody DishForm form) {
        validate(form);
        Dish dish = dishes.selectById(id);
        if (dish == null) {
            throw new ApiException("That dish no longer exists");
        }
        apply(dish, form);
        dishes.updateById(dish);
        return ApiResponse.ok(dish);
    }

    /** Toggling status is what hides a dish from v_available_menu. */
    @PutMapping("/{id}/status/{status}")
    public ApiResponse<Void> setStatus(@PathVariable Integer id, @PathVariable Integer status) {
        if (status != 0 && status != 1) {
            throw new ApiException("The status must be 0 (unavailable) or 1 (available)");
        }
        Dish dish = dishes.selectById(id);
        if (dish == null) {
            throw new ApiException("That dish no longer exists");
        }
        dish.setStatus(status);
        dishes.updateById(dish);
        return ApiResponse.ok();
    }

    /**
     * SETMEAL_DISH references DISH with ON DELETE RESTRICT, and ORDER_ITEM
     * keeps the history with ON DELETE SET NULL, so only set-meal membership
     * and live carts can block a delete.
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Integer id) {
        if (dishes.selectById(id) == null) {
            throw new ApiException("That dish no longer exists");
        }
        long inSetMeals = setmealDishes.selectCount(
                new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getDishId, id));
        if (inSetMeals > 0) {
            throw new ApiException("This dish belongs to " + inSetMeals
                    + " set meal(s). Remove it from them first.");
        }
        long inCarts = cartItems.selectCount(
                new LambdaQueryWrapper<CartItem>().eq(CartItem::getDishId, id));
        if (inCarts > 0) {
            throw new ApiException("This dish is in " + inCarts
                    + " customer cart(s). Mark it unavailable instead of deleting it.");
        }
        dishes.deleteById(id);
        return ApiResponse.ok();
    }

    private void validate(DishForm form) {
        if (form == null || form.dishName() == null || form.dishName().isBlank()) {
            throw new ApiException("The dish name is required");
        }
        if (form.dishName().trim().length() > 64) {
            throw new ApiException("The dish name cannot be longer than 64 characters");
        }
        if (form.price() == null || form.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException("The price must be greater than zero");
        }
        if (form.categoryId() == null || categories.selectById(form.categoryId()) == null) {
            throw new ApiException("Choose an existing category");
        }
    }

    private void apply(Dish dish, DishForm form) {
        dish.setDishName(form.dishName().trim());
        dish.setPrice(form.price());
        dish.setImageUrl(form.imageUrl());
        dish.setStatus(form.status() == null ? 1 : form.status());
        dish.setCategoryId(form.categoryId());
    }
}
