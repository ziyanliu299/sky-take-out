package com.sky.takeout.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.entity.Category;
import com.sky.takeout.entity.Dish;
import com.sky.takeout.entity.SetMeal;
import com.sky.takeout.mapper.CategoryMapper;
import com.sky.takeout.mapper.DishMapper;
import com.sky.takeout.mapper.SetMealMapper;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** CRUD over CATEGORY. category_type is 1 for dishes and 2 for set meals. */
@RestController
@RequestMapping("/api/admin/category")
public class CategoryController {

    private final CategoryMapper categories;
    private final DishMapper dishes;
    private final SetMealMapper setMeals;

    public CategoryController(CategoryMapper categories, DishMapper dishes, SetMealMapper setMeals) {
        this.categories = categories;
        this.dishes = dishes;
        this.setMeals = setMeals;
    }

    public record CategoryForm(String categoryName, Integer categoryType) {}

    @GetMapping
    public ApiResponse<List<Category>> list(@RequestParam(required = false) Integer type) {
        LambdaQueryWrapper<Category> query = new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getCategoryType).orderByAsc(Category::getCategoryName);
        if (type != null) {
            query.eq(Category::getCategoryType, type);
        }
        return ApiResponse.ok(categories.selectList(query));
    }

    @PostMapping
    public ApiResponse<Category> create(@RequestBody CategoryForm form) {
        validate(form);
        Category category = new Category();
        category.setCategoryName(form.categoryName().trim());
        category.setCategoryType(form.categoryType());
        categories.insert(category);
        return ApiResponse.ok(category);
    }

    @PutMapping("/{id}")
    public ApiResponse<Category> update(@PathVariable Integer id, @RequestBody CategoryForm form) {
        validate(form);
        Category category = categories.selectById(id);
        if (category == null) {
            throw new ApiException("That category no longer exists");
        }
        category.setCategoryName(form.categoryName().trim());
        category.setCategoryType(form.categoryType());
        categories.updateById(category);
        return ApiResponse.ok(category);
    }

    /**
     * DISH and SET_MEAL reference CATEGORY with ON DELETE RESTRICT, so the
     * database would refuse this anyway. Checking first lets us name the
     * blocking rows instead of surfacing a raw constraint error.
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Integer id) {
        if (categories.selectById(id) == null) {
            throw new ApiException("That category no longer exists");
        }
        long dishCount = dishes.selectCount(new LambdaQueryWrapper<Dish>().eq(Dish::getCategoryId, id));
        long mealCount = setMeals.selectCount(new LambdaQueryWrapper<SetMeal>().eq(SetMeal::getCategoryId, id));
        if (dishCount + mealCount > 0) {
            throw new ApiException("This category still holds " + dishCount + " dish(es) and "
                    + mealCount + " set meal(s). Move or delete them first.");
        }
        categories.deleteById(id);
        return ApiResponse.ok();
    }

    private void validate(CategoryForm form) {
        if (form == null || form.categoryName() == null || form.categoryName().isBlank()) {
            throw new ApiException("The category name is required");
        }
        if (form.categoryName().trim().length() > 32) {
            throw new ApiException("The category name cannot be longer than 32 characters");
        }
        if (form.categoryType() == null || (form.categoryType() != 1 && form.categoryType() != 2)) {
            throw new ApiException("The category type must be 1 (dishes) or 2 (set meals)");
        }
    }
}
