package com.restock.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Store owner / merchant account (table {@code t_merchant}).
 */
@Data
@TableName("t_merchant")
public class Merchant {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String storeName;

    /** Membership tier: SILVER, GOLD or UNLIMITED PRO. */
    private String tier;

    private BigDecimal creditBalance;

    /** 1 = active, 0 = disabled. */
    private Integer status;
}
