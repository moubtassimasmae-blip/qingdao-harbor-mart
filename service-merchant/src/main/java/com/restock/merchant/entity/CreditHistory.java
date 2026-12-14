package com.restock.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Credit balance history for merchants (table {@code t_credit_history}).
 */
@Data
@TableName("t_credit_history")
public class CreditHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long merchantId;

    private BigDecimal amount;

    /** Transaction type: TOPUP, DEDUCT, REFUND. */
    private String type;

    private String description;

    private LocalDateTime createdAt;
}
