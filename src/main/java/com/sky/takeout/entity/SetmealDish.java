package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * SETMEAL_DISH, the M:N CONTAINS relationship between SET_MEAL and DISH.
 * The primary key is (setmeal_id, dish_id); MyBatis-Plus only tracks one
 * key column, so rows are always addressed through query wrappers.
 */
@Data
@TableName("SETMEAL_DISH")
public class SetmealDish {
    @TableId(value = "setmeal_id", type = IdType.INPUT)
    private Integer setmealId;
    private Integer dishId;
    private Integer quantity;
}
