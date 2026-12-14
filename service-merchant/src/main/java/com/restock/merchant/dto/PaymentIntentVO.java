package com.restock.merchant.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Client-facing view of a payment intent. {@code codeUrl} / {@code redirectUrl}
 * carry the provider's real checkout data; a client must never treat anything
 * other than {@code status == "PAID"} as a settled payment.
 */
@Data
public class PaymentIntentVO {

    private String intentNo;
    private Long merchantId;
    private String provider;
    private String kind;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String codeUrl;
    private String redirectUrl;
    private String providerRef;
    private String reference;
    private String message;
    private LocalDateTime createdAt;
}
