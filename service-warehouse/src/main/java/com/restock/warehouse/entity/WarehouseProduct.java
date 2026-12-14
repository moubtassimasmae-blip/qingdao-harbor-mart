package com.restock.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Wholesale product stock kept by the warehouse (table {@code t_warehouse_product}).
 */
@Data
@TableName("t_warehouse_product")
public class WarehouseProduct {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String skuCode;

    private String productName;

    private BigDecimal wholesalePrice;

    private Integer minOrderQty;

    private Integer availableStock;
}
