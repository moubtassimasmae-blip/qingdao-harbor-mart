package com.restock.procurement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Restock (wholesale purchase) order (table {@code t_restock_order}).
 */
@Data
@TableName("t_restock_order")
public class RestockOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long merchantId;

    private Long productId;

    private Integer quantity;

    private BigDecimal unitPrice;

    private BigDecimal totalAmount;

    /** APPROVED / DISPATCHED / CANCELLED. */
    private String orderStatus;

    /** Warehouse instance that fulfilled the order (e.g. "8081"). */
    private String warehouseNode;

    private Long approverId;

    private String approvalRemark;

    /** Idempotency key that guards against duplicate orders / double deductions. */
    private String idempotencyKey;

    private LocalDateTime createdAt;
}
