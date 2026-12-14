package com.restock.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A payment intent opened against a live provider (table {@code t_payment_intent}).
 *
 * <p>An intent tracks the provider's own status; the merchant's credit is only
 * increased when the intent reaches {@code PAID}, which happens
 * <em>only</em> after the provider confirms (synchronously for cards, or via a
 * signature-verified callback for QR / redirect flows).</p>
 */
@Data
@TableName("t_payment_intent")
public class PaymentIntent {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PAID = "PAID";
    public static final String STATUS_FAILED = "FAILED";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Public, unique intent reference returned to the client. */
    private String intentNo;

    private Long merchantId;

    private String provider;

    /** Client checkout kind: QRCODE, CARD or REDIRECT. */
    private String kind;

    private BigDecimal amount;

    private String currency;

    /** PENDING / PAID / FAILED. */
    private String status;

    /** Provider payload to render as a QR (QR providers). */
    private String codeUrl;

    /** Provider hosted checkout / approve URL (redirect providers). */
    private String redirectUrl;

    /** Provider-side reference. */
    private String providerRef;

    /** Caller reference echoed back by the provider. */
    private String reference;

    /** Provider status / error message, surfaced verbatim. */
    private String message;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
