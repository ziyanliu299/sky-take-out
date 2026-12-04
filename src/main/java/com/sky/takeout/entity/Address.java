package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** ADDRESS relation: a customer's delivery address book. */
@Data
@TableName("ADDRESS")
public class Address {
    @TableId(value = "address_id", type = IdType.AUTO)
    private Integer addressId;
    private Integer customerId;
    private String recipientName;
    private String recipientPhone;
    private String addressDetail;
    private Integer isDefault;
}
