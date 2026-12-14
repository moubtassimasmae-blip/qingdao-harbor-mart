package com.restock.procurement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Supplier Evaluation entity (table {@code t_supplier_evaluation}).
 */
@Data
@TableName("t_supplier_evaluation")
public class SupplierEvaluation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long supplierId;

    private BigDecimal rating;

    private String review;

    private Long evaluatorId;

    private LocalDateTime evaluatedAt;
}
