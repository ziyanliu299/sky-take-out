package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Category;
import com.sky.takeout.entity.Dish;
import com.sky.takeout.entity.SetMeal;
import com.sky.takeout.entity.SetmealDish;
import com.sky.takeout.mapper.CategoryMapper;
import com.sky.takeout.mapper.DishMapper;
import com.sky.takeout.mapper.SetMealMapper;
import com.sky.takeout.mapper.SetmealDishMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The public menu. The item list is read from v_available_menu, the view
 * defined in dbDDL.sql that unions the available dishes and set meals with
 * their category names, so the customer site and the view stay in step by
 * construction.
 */
@RestController
@RequestMapping("/api/user/menu")
public class MenuController {

    private final JdbcTemplate jdbc;
    private final CategoryMapper categories;
    private final DishMapper dishes;
    private final SetMealMapper setMeals;
    private final SetmealDishMapper members;

    public MenuController(JdbcTemplate jdbc, CategoryMapper categories, DishMapper dishes,
                          SetMealMapper setMeals, SetmealDishMapper members) {
        this.jdbc = jdbc;
        this.categories = categories;
        this.dishes = dishes;
        this.setMeals = setMeals;
        this.members = members;
    }

    @GetMapping("/categories")
    public ApiResponse<List<Category>> categories() {
        return ApiResponse.ok(categories.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getCategoryType).orderByAsc(Category::getCategoryName)));
    }

    /** Straight from the v_available_menu view. */
    @GetMapping("/available")
    public ApiResponse<List<Map<String, Object>>> available() {
        return ApiResponse.ok(jdbc.queryForList(
                "SELECT item_type, item_id, item_name, price, image_url, category_name "
                        + "FROM v_available_menu ORDER BY category_name, item_name"));
    }

    /** What a set meal contains, so customers can see it before adding it. */
    @GetMapping("/setmeal/{id}/dishes")
    public ApiResponse<List<Map<String, Object>>> setmealDishes(@PathVariable Integer id) {
        SetMeal setMeal = setMeals.selectById(id);
        if (setMeal == null) {
            throw new ApiException("That set meal no longer exists");
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SetmealDish member : members.selectList(
                new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getSetmealId, id))) {
            Dish dish = dishes.selectById(member.getDishId());
            if (dish != null) {
                rows.add(Map.of(
                        "dishId", dish.getDishId(),
                        "dishName", dish.getDishName(),
                        "quantity", member.getQuantity()));
            }
        }
        return ApiResponse.ok(rows);
    }
}
