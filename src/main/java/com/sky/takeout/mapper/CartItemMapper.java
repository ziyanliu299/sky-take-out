package com.sky.takeout.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.takeout.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface CartItemMapper extends BaseMapper<CartItem> {

    /** Calls the fn_cart_subtotal function defined in dbDDL.sql. */
    @Select("SELECT fn_cart_subtotal(#{customerId})")
    BigDecimal cartSubtotal(@Param("customerId") Integer customerId);
}
