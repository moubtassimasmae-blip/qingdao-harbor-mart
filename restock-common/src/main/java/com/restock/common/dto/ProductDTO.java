package com.restock.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Wholesale product shared across services.
 */
@Data
public class ProductDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String skuCode;
    private String productName;
    private BigDecimal wholesalePrice;
    private Integer minOrderQty;
    private Integer availableStock;
    /** Currently active warehouse promotion multiplier (e.g. 0.98 = 2% off). */
    private BigDecimal promoRate;
    /** Which warehouse instance served this response (server.port), e.g. 8081/8082. */
    private Integer servedByPort;
}
