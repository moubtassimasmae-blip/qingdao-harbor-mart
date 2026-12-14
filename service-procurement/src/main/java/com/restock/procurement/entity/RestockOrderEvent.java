package com.restock.procurement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * A single lifecycle event recorded against a restock order (table {@code t_restock_order_event}).
 * Forms the order's audit / event timeline.
 */
@Data
@TableName("t_restock_order_event")
public class RestockOrderEvent {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    /** CREATED_APPROVED / DISPATCHED / CANCELLED_REFUNDED. */
    private String eventType;

    /** Order status reached by this event. */
    private String orderStatus;

    /** Warehouse instance (port) involved, when relevant. */
    private String warehouseNode;

    private String detail;

    private LocalDateTime createdAt;
}
