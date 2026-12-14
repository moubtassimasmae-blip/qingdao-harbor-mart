package com.restock.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Aggregated view of a restock order enriched with merchant and product data,
 * plus the ordered audit / event timeline of the order lifecycle.
 */
@Data
public class RestockOrderAggregateVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String orderNo;
    private Integer quantity;
    private BigDecimal totalAmount;
    private String orderStatus;
    private String warehouseNode;
    private MerchantDTO merchant;
    private ProductDTO product;
    private LocalDateTime createdAt;

    /** Ordered lifecycle events (CREATED_APPROVED -> DISPATCHED / CANCELLED_REFUNDED). */
    private List<OrderEventVO> events;

    /**
     * True when this response was served from an existing order because the request
     * carried an Idempotency-Key that was already processed (no new order was created).
     */
    private boolean duplicate;
}
