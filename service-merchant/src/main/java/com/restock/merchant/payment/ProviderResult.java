package com.restock.merchant.payment;

import lombok.Data;

/**
 * Normalised result of a provider create-intent call. Exactly one of
 * {@code codeUrl} (QR providers), {@code redirectUrl} (hosted providers) or a
 * terminal {@code paid} status is expected per provider kind.
 */
@Data
public class ProviderResult {

    /** Payload to render as a QR code (Alipay / WeChat / UnionPay QR). */
    private String codeUrl;

    /** Hosted checkout / approve URL for redirect providers. */
    private String redirectUrl;

    /** Provider-side reference (trade no / order id / charge id). */
    private String providerRef;

    /** Raw provider status message, surfaced to the caller as-is. */
    private String message;

    /** True only when the provider has already confirmed the charge. */
    private boolean paid;

    /** True when the provider explicitly declined / failed the charge. */
    private boolean failed;
}
