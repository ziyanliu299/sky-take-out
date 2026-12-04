package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.CartItem;
import com.sky.takeout.entity.Dish;
import com.sky.takeout.entity.SetMeal;
import com.sky.takeout.entity.SetmealDish;
import com.sky.takeout.mapper.CartItemMapper;
import com.sky.takeout.mapper.CategoryMapper;
import com.sky.takeout.mapper.DishMapper;
import com.sky.takeout.mapper.SetMealMapper;
import com.sky.takeout.mapper.SetmealDishMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * CRUD over SET_MEAL together with its SETMEAL_DISH membership rows, which
 * carry the CONTAINS relationship and its quantity attribute.
 */
@RestController
@RequestMapping("/api/admin/setmeal")
public class SetMealController {

    private final SetMealMapper setMeals;
    private final SetmealDishMapper members;
    private final CategoryMapper categories;
    private final DishMapper dishes;
    private final CartItemMapper cartItems;

    public SetMealController(SetMealMapper setMeals, SetmealDishMapper members,
                             CategoryMapper categories, DishMapper dishes, CartItemMapper cartItems) {
        this.setMeals = setMeals;
        this.members = members;
        this.categories = categories;
        this.dishes = dishes;
        this.cartItems = cartItems;
    }

    public record Member(Integer dishId, Integer quantity) {}

    public record SetMealForm(String setmealName, BigDecimal price, String imageUrl,
                              Integer status, Integer categoryId, List<Member> dishes) {}

    public record SetMealDetail(SetMeal setMeal, List<MemberView> members) {}

    public record MemberView(Integer dishId, String dishName, Integer quantity, BigDecimal price) {}

    @GetMapping
    public ApiResponse<List<SetMeal>> list() {
        return ApiResponse.ok(setMeals.selectList(
                new LambdaQueryWrapper<SetMeal>().orderByAsc(SetMeal::getSetmealId)));
    }

    @GetMapping("/{id}")
    public ApiResponse<SetMealDetail> detail(@PathVariable Integer id) {
        SetMeal setMeal = setMeals.selectById(id);
        if (setMeal == null) {
            throw new ApiException("That set meal no longer exists");
        }
        return ApiResponse.ok(new SetMealDetail(setMeal, membersOf(id)));
    }

    @PostMapping
    @Transactional
    public ApiResponse<SetMeal> create(@RequestBody SetMealForm form) {
        validate(form);
        SetMeal setMeal = new SetMeal();
        apply(setMeal, form);
        setMeals.insert(setMeal);
        replaceMembers(setMeal.getSetmealId(), form.dishes());
        return ApiResponse.ok(setMeal);
    }

    @PutMapping("/{id}")
    @Transactional
    public ApiResponse<SetMeal> update(@PathVariable Integer id, @RequestBody SetMealForm form) {
        validate(form);
        SetMeal setMeal = setMeals.selectById(id);
        if (setMeal == null) {
            throw new ApiException("That set meal no longer exists");
        }
        apply(setMeal, form);
        setMeals.updateById(setMeal);
        replaceMembers(id, form.dishes());
        return ApiResponse.ok(setMeal);
    }

    @PutMapping("/{id}/status/{status}")
    public ApiResponse<Void> setStatus(@PathVariable Integer id, @PathVariable Integer status) {
        if (status != 0 && status != 1) {
            throw new ApiException("The status must be 0 (unavailable) or 1 (available)");
        }
        SetMeal setMeal = setMeals.selectById(id);
        if (setMeal == null) {
            throw new ApiException("That set meal no longer exists");
        }
        setMeal.setStatus(status);
        setMeals.updateById(setMeal);
        return ApiResponse.ok();
    }

    /** SETMEAL_DISH cascades, so only live carts block the delete. */
    @DeleteMapping("/{id}")
    @Transactional
    public ApiResponse<Void> delete(@PathVariable Integer id) {
        if (setMeals.selectById(id) == null) {
            throw new ApiException("That set meal no longer exists");
        }
        long inCarts = cartItems.selectCount(
                new LambdaQueryWrapper<CartItem>().eq(CartItem::getSetmealId, id));
        if (inCarts > 0) {
            throw new ApiException("This set meal is in " + inCarts
                    + " customer cart(s). Mark it unavailable instead of deleting it.");
        }
        members.delete(new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getSetmealId, id));
        setMeals.deleteById(id);
        return ApiResponse.ok();
    }

    private List<MemberView> membersOf(Integer setmealId) {
        List<MemberView> views = new ArrayList<>();
        for (SetmealDish row : members.selectList(
                new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getSetmealId, setmealId))) {
            Dish dish = dishes.selectById(row.getDishId());
            views.add(new MemberView(row.getDishId(),
                    dish == null ? "(removed dish)" : dish.getDishName(),
                    row.getQuantity(),
                    dish == null ? BigDecimal.ZERO : dish.getPrice()));
        }
        return views;
    }

    private void replaceMembers(Integer setmealId, List<Member> wanted) {
        members.delete(new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getSetmealId, setmealId));
        for (Member member : wanted) {
            SetmealDish row = new SetmealDish();
            row.setSetmealId(setmealId);
            row.setDishId(member.dishId());
            row.setQuantity(member.quantity() == null ? 1 : member.quantity());
            members.insert(row);
        }
    }

    private void validate(SetMealForm form) {
        if (form == null || form.setmealName() == null || form.setmealName().isBlank()) {
            throw new ApiException("The set meal name is required");
        }
        if (form.price() == null || form.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException("The price must be greater than zero");
        }
        if (form.categoryId() == null || categories.selectById(form.categoryId()) == null) {
            throw new ApiException("Choose an existing category");
        }
        if (form.dishes() == null || form.dishes().isEmpty()) {
            throw new ApiException("A set meal must contain at least one dish");
        }
        for (Member member : form.dishes()) {
            if (member.dishId() == null || dishes.selectById(member.dishId()) == null) {
                throw new ApiException("One of the chosen dishes does not exist");
            }
            if (member.quantity() != null && member.quantity() < 1) {
                throw new ApiException("Each dish quantity must be at least 1");
            }
        }
    }

    private void apply(SetMeal setMeal, SetMealForm form) {
        setMeal.setSetmealName(form.setmealName().trim());
        setMeal.setPrice(form.price());
        setMeal.setImageUrl(form.imageUrl());
        setMeal.setStatus(form.status() == null ? 1 : form.status());
        setMeal.setCategoryId(form.categoryId());
    }
}
