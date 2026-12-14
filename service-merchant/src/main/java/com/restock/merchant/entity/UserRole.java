package com.restock.merchant.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * User-Role relationship (table {@code t_user_role}).
 */
@Data
@TableName("t_user_role")
public class UserRole {

    private Long userId;

    private Long roleId;
}
