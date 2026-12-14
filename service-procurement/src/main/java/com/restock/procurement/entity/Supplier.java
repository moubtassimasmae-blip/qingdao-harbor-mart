package com.restock.procurement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Supplier entity (table {@code t_supplier}).
 */
@Data
@TableName("t_supplier")
public class Supplier {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String contactInfo;

    private String address;

    private String category;

    /** 1: Active, 0: Inactive. */
    private Integer status;
}
