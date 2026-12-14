package com.restock.procurement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Refund record for a returned order (table {@code t_refund_record}).
 */
@Data
@TableName("t_refund_record")
public class RefundRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long returnId;

    private BigDecimal amount;

    /** PENDING, COMPLETED. */
    private String status;

    private LocalDateTime createdAt;
}
