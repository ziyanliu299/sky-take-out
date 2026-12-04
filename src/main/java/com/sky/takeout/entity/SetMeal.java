package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

/** SET_MEAL relation. */
@Data
@TableName("SET_MEAL")
public class SetMeal {
    @TableId(value = "setmeal_id", type = IdType.AUTO)
    private Integer setmealId;
    private String setmealName;
    private BigDecimal price;
    private String imageUrl;
    private Integer status;
    private Integer categoryId;
}
