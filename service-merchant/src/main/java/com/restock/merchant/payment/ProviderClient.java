package com.restock.merchant.payment;

import com.restock.merchant.dto.CreatePaymentIntentRequest;

/**
 * Talks to a configured payment provider. Implementations perform the real
 * outbound call: they never invent a {@code code_url} or a paid status.
 */
public interface ProviderClient {

    /**
     * Open an intent with the provider and return its real response.
     *
     * @throws ProviderException when the provider is unreachable, rejects the
     *         request, or responds without the expected payload.
     */
    ProviderResult createIntent(PaymentProvider provider, CreatePaymentIntentRequest request, String intentNo);

    /**
     * Verify the signature of an asynchronous provider callback.
     *
     * @param rawBody   the exact bytes the provider signed
     * @param signature the base64 HMAC-SHA256 signature supplied by the provider
     * @param secret    the configured signing secret
     * @return {@code true} only when the signature matches
     */
    boolean verifyCallback(String rawBody, String signature, String secret);
}
