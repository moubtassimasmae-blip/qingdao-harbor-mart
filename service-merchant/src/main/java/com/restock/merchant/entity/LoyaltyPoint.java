package com.restock.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Loyalty points for merchants (table {@code t_loyalty_point}).
 */
@Data
@TableName("t_loyalty_point")
public class LoyaltyPoint {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long merchantId;

    private Integer points;

    private LocalDateTime updatedAt;
}
