package com.restock.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * A single lifecycle event recorded against a restock order (audit / event timeline).
 *
 * <p>Examples: {@code CREATED_APPROVED}, {@code DISPATCHED}, {@code CANCELLED_REFUNDED}.</p>
 */
@Data
public class OrderEventVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Lifecycle transition name, e.g. CREATED_APPROVED / DISPATCHED / CANCELLED_REFUNDED. */
    private String eventType;

    /** Order status reached by this event (APPROVED / DISPATCHED / CANCELLED). */
    private String status;

    /** Warehouse instance (port) involved at the time of the event, when relevant. */
    private String warehouseNode;

    /** Human-readable detail describing the action. */
    private String detail;

    private LocalDateTime createdAt;
}
