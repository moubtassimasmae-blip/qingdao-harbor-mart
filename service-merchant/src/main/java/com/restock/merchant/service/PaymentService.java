package com.restock.merchant.service;

import com.restock.merchant.dto.CreatePaymentIntentRequest;
import com.restock.merchant.dto.PaymentIntentVO;
import com.restock.merchant.dto.ProviderStatusVO;

import java.util.List;

/**
 * Live payment orchestration for credit top-ups.
 *
 * <p>Nothing here fabricates a result: an intent is created against the real
 * provider, its genuine response ({@code code_url} / {@code redirect_url} /
 * status) is returned, and merchant credit is only added once the provider
 * confirms the charge.</p>
 */
public interface PaymentService {

    /** Live configuration status of every supported provider. */
    List<ProviderStatusVO> listProviders();

    /** Open a payment intent with a live provider. */
    PaymentIntentVO createIntent(CreatePaymentIntentRequest request);

    /** Fetch a previously created intent by its public reference. */
    PaymentIntentVO getIntent(String intentNo);

    /**
     * Settle an intent from a provider callback. The callback signature is
     * verified before any credit is added.
     *
     * @param intentNo  the intent the callback refers to
     * @param rawBody   the exact callback body
     * @param signature the provider {@code X-Pay-Signature} header
     */
    PaymentIntentVO confirmIntent(String intentNo, String rawBody, String signature);
}
