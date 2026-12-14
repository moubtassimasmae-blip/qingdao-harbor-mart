package com.restock.warehouse.service;

import com.restock.common.dto.ProductDTO;

import java.math.BigDecimal;
import java.util.List;

public interface WarehouseService {

    ProductDTO getProduct(Long id);

    List<ProductDTO> listProducts();

    /** Deduct stock for a restock order; fails when stock is insufficient. */
    ProductDTO deductStock(Long id, Integer quantity);

    /** Restore stock (used when an order is cancelled). */
    ProductDTO restoreStock(Long id, Integer quantity);

    /** Port of the warehouse instance currently serving the request (load-balancing demo). */
    Integer getServedByPort();

    /** Currently active bulk discount / promotion multiplier (refreshable via Nacos). */
    BigDecimal getPromoRate();
}
