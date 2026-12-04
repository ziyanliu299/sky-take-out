package com.sky.takeout.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** RIDER relation. rider_status is 0 disabled, 1 available, 2 busy; the
 *  delivery triggers move riders between 1 and 2 on their own. */
@Data
@TableName("RIDER")
public class Rider {
    @TableId(value = "rider_id", type = IdType.AUTO)
    private Integer riderId;
    private String riderName;
    private String riderPhone;
    private Integer riderStatus;
}
