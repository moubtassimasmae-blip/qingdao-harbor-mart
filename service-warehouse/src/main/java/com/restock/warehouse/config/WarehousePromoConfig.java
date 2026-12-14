package com.restock.warehouse.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Refreshable wholesale pricing configuration.
 *
 * <p>The bulk discount rate is read from {@code bulk.discount.rate} and, thanks to
 * {@link RefreshScope}, is re-read whenever a Spring Cloud refresh event fires - e.g. after a
 * change is published in Nacos, or after {@code POST /actuator/refresh} for local runs.
 * No restart is required.</p>
 */
@Component
@RefreshScope
public class WarehousePromoConfig {

    /** 0.98 = 2% off every wholesale order; 1.00 = no promotion. */
    @Value("${bulk.discount.rate:1.00}")
    private BigDecimal bulkDiscountRate;

    public BigDecimal getBulkDiscountRate() {
        return bulkDiscountRate == null ? BigDecimal.ONE : bulkDiscountRate;
    }
}
