package com.restock.merchant.dto;

import lombok.Data;

import java.util.List;

/**
 * Live configuration status of a payment provider, so the client can show an
 * accurate "configured" / "credentials required" badge plus the exact missing
 * keys (instead of guessing from build-time variables).
 */
@Data
public class ProviderStatusVO {

    private String id;
    private String displayName;
    private String kind;
    private boolean configured;

    /** Full configuration keys still missing, e.g. {@code payment.providers.alipay.app-id}. */
    private List<String> missing;
}
