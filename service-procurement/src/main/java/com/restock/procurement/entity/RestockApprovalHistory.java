package com.restock.procurement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Approval history for restock requests (table {@code t_restock_approval_history}).
 */
@Data
@TableName("t_restock_approval_history")
public class RestockApprovalHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long approverId;

    /** APPROVE, REJECT. */
    private String action;

    private String remark;

    private LocalDateTime createdAt;
}
