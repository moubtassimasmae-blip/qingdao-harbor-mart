package com.restock.merchant.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Request to open a payment intent with a live provider.
 */
@Data
public class CreatePaymentIntentRequest {

    /** Merchant whose credit is being topped up. */
    private Long merchantId;

    /** Provider id: {@code alipay}, {@code wechat}, {@code visa}, {@code paypal}, {@code unionpay}. */
    private String provider;

    /** Amount to charge, in {@code currency} units (USD). */
    private BigDecimal amount;

    /** ISO currency code; defaults to USD when omitted. */
    private String currency;

    /** Caller reference (order no / top-up id) echoed back by the provider. */
    private String reference;

    /** Card details, required for card providers only. */
    private CardDetails card;
}
