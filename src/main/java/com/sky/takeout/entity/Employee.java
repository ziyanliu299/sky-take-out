package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** Maps the EMPLOYEE relation (Phase 2, Step 6). */
@Data
@TableName("EMPLOYEE")
public class Employee {
    @TableId(value = "employee_id", type = IdType.AUTO)
    private Integer employeeId;
    private String username;
    private String passwordHash;
    private String name;
    private Integer status;
}
