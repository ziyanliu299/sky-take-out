package com.sky.takeout.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.takeout.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.mapping.StatementType;

import java.util.Map;

@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {

    /**
     * Calls sp_place_order, the stored procedure from dbDDL.sql that performs
     * the whole checkout as one transaction. The generated order id comes back
     * in the orderId entry of the same map.
     */
    @Select("{CALL sp_place_order("
            + "#{customerId,mode=IN,jdbcType=INTEGER}, "
            + "#{addressId,mode=IN,jdbcType=INTEGER}, "
            + "#{couponId,mode=IN,jdbcType=INTEGER}, "
            + "#{orderId,mode=OUT,jdbcType=INTEGER})}")
    @Options(statementType = StatementType.CALLABLE)
    void placeOrder(Map<String, Object> params);

    /**
     * Sets the session variable that trg_orders_after_update copies into
     * CANCELLED_ORDER.cancellation_reason. Must run on the same connection as
     * the UPDATE that follows it, so callers keep both in one transaction.
     */
    @Update("SET @cancel_reason = #{reason}")
    void setCancelReason(@Param("reason") String reason);
}
