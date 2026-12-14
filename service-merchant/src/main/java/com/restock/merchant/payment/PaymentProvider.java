package com.restock.merchant.payment;

import com.restock.common.exception.BizException;

import java.util.List;
import java.util.Locale;

/**
 * The payment providers the platform can settle through.
 *
 * <p>Each provider declares the {@code kind} of checkout flow it drives on the
 * client (a scannable QR code, a card form, or a hosted redirect) and the exact
 * configuration keys that must be present for a live charge to be attempted.
 * A provider with any of those keys missing is treated as <em>not configured</em>
 * and can never produce a payment: the API returns a clear
 * "credentials required" error instead of fabricating a result.</p>
 */
public enum PaymentProvider {

    /** Alipay - scanned QR (Cloud QuickPay style). */
    ALIPAY("alipay", "Alipay", Kind.QRCODE, List.of("app-id")),

    /** WeChat Pay - scanned QR (Native pay). */
    WECHAT("wechat", "WeChat Pay", Kind.QRCODE, List.of("mch-id")),

    /** Visa / card payments - inline card form. */
    VISA("visa", "Visa Card", Kind.CARD, List.of("merchant-id")),

    /** PayPal - hosted redirect to the PayPal approve page. */
    PAYPAL("paypal", "PayPal", Kind.REDIRECT, List.of("client-id")),

    /** UnionPay - hosted redirect to the acquirer payment page / QR. */
    UNIONPAY("unionpay", "UnionPay", Kind.REDIRECT, List.of("merchant-id"));

    /** The client-side checkout flow a provider drives. */
    public enum Kind {
        /** Render a scannable QR from the provider {@code code_url}. */
        QRCODE,
        /** Collect card details inline and submit them for a real charge. */
        CARD,
        /** Hand the shopper off to the provider's hosted page. */
        REDIRECT
    }

    private final String id;
    private final String displayName;
    private final Kind kind;
    private final List<String> providerKeys;

    PaymentProvider(String id, String displayName, Kind kind, List<String> providerKeys) {
        this.id = id;
        this.displayName = displayName;
        this.kind = kind;
        this.providerKeys = providerKeys;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public Kind kind() {
        return kind;
    }

    /**
     * The leaf configuration keys required for a live payment. Every provider
     * needs an {@code endpoint} (where the provider API lives) and a
     * {@code signing-secret} (used to sign the outgoing request and verify the
     * asynchronous callback), plus the provider-specific identifier.
     */
    public List<String> configKeyNames() {
        List<String> keys = new java.util.ArrayList<>();
        keys.add("endpoint");
        keys.add("signing-secret");
        keys.addAll(providerKeys);
        return keys;
    }

    /**
     * The full configuration keys required for a live payment, formatted as
     * {@code payment.providers.<id>.<key>}.
     */
    public List<String> configKeys() {
        List<String> keys = new java.util.ArrayList<>();
        configKeyNames().forEach(k -> keys.add(property(k)));
        return keys;
    }

    private String property(String key) {
        return "payment.providers." + id + "." + key;
    }

    /** Resolve a provider by its wire id (case-insensitive). */
    public static PaymentProvider from(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(400, "Payment provider is required");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (PaymentProvider p : values()) {
            if (p.id.equals(normalized)) {
                return p;
            }
        }
        throw new BizException(400, "Unknown payment provider: " + raw);
    }
}
