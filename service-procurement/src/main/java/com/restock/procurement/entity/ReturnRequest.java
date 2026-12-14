package com.restock.procurement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Return request for a restock order (table {@code t_return_request}).
 */
@Data
@TableName("t_return_request")
public class ReturnRequest {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private String reason;

    /** PENDING, APPROVED, REJECTED. */
    private String status;

    private LocalDateTime createdAt;
}
