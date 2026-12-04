package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** CUSTOMER relation. The design keeps only the credentials here; the
 *  recipient name and phone live on ADDRESS. */
@Data
@TableName("CUSTOMER")
public class Customer {
    @TableId(value = "customer_id", type = IdType.AUTO)
    private Integer customerId;
    private String username;
    private String passwordHash;
}
