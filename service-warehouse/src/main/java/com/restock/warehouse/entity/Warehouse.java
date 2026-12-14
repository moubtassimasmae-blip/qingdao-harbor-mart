package com.restock.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Multiple Warehouses (table {@code t_warehouse}).
 */
@Data
@TableName("t_warehouse")
public class Warehouse {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String location;

    /**
     * 1: active, 0: maintenance
     */
    private Integer status;
}
