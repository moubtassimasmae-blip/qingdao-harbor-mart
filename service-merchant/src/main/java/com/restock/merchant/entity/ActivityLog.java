package com.restock.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Audit logs for user actions (table {@code t_activity_log}).
 */
@Data
@TableName("t_activity_log")
public class ActivityLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String action;

    private String module;

    private String details;

    private String ipAddress;

    private LocalDateTime createdAt;
}
