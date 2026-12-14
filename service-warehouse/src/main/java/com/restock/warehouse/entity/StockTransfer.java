package com.restock.warehouse.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Stock transfers between warehouses (table {@code t_stock_transfer}).
 */
@Data
@TableName("t_stock_transfer")
public class StockTransfer {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long fromWarehouseId;

    private Long toWarehouseId;

    private Long productId;

    private Integer quantity;

    /**
     * PENDING, COMPLETED, CANCELLED
     */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
