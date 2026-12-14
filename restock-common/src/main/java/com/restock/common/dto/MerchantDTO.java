package com.restock.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Merchant / store-owner profile shared across services.
 */
@Data
public class MerchantDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String username;
    private String storeName;
    /** Membership tier: SILVER (5% off), GOLD (10% off) or UNLIMITED PRO (18% off). */
    private String tier;
    private BigDecimal creditBalance;
    /** 1 = active, 0 = disabled. */
    private Integer status;
}
