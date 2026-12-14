package com.restock.merchant.payment;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Live payment provider configuration, bound from the {@code payment.*} block.
 *
 * <p>Example {@code application.yml}:</p>
 * <pre>
 * payment:
 *   timeout-ms: 8000
 *   providers:
 *     alipay:
 *       endpoint: https://openapi.alipay.com/gateway.do
 *       app-id: ${ALIPAY_APP_ID:}
 *       signing-secret: ${ALIPAY_SIGNING_SECRET:}
 * </pre>
 *
 * <p>Providers are supplied as a nested map ({@code provider id -> key -> value})
 * so a new provider never requires a code change in the configuration model. A
 * provider whose keys are absent or blank simply reports as not configured.</p>
 */
@Data
@ConfigurationProperties(prefix = "payment")
public class PaymentProperties {

    /** Provider id ({@code alipay}, {@code wechat}, ...) mapped to its credentials. */
    private Map<String, Map<String, String>> providers = new LinkedHashMap<>();

    /** Connect / read timeout (ms) for outbound provider calls. */
    private int timeoutMs = 8000;

    /** The configured (non-blank) values for a provider, or an empty map. */
    public Map<String, String> forProvider(String providerId) {
        Map<String, String> raw = providers == null ? null : providers.get(providerId);
        Map<String, String> clean = new LinkedHashMap<>();
        if (raw != null) {
            raw.forEach((k, v) -> {
                if (v != null && !v.isBlank()) {
                    clean.put(k, v.trim());
                }
            });
        }
        return clean;
    }
}
