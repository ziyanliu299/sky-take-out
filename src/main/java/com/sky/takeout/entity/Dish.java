package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

/** DISH relation. */
@Data
@TableName("DISH")
public class Dish {
    @TableId(value = "dish_id", type = IdType.AUTO)
    private Integer dishId;
    private String dishName;
    private BigDecimal price;
    private String imageUrl;
    private Integer status;
    private Integer categoryId;
}
