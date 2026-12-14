package com.restock.common.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * Request payload for creating a restock (wholesale purchase) order.
 */
@Data
public class RestockRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long merchantId;
    private Long productId;
    private Integer quantity;
}
