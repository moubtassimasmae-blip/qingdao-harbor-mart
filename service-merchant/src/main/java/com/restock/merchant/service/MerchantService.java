package com.restock.merchant.service;

import com.restock.common.dto.MerchantDTO;
import com.restock.merchant.dto.LoginResponse;

import java.math.BigDecimal;

public interface MerchantService {

    /**
     * Authenticate a shop owner; rejects disabled (status != 1) accounts.
     * Returns the merchant profile together with a freshly issued JWT that the
     * API gateway validates on every protected request.
     */
    LoginResponse login(String username, String password);

    MerchantDTO getById(Long id);

    /** Deduct credit for a restock order; fails when balance is insufficient. */
    MerchantDTO deductCredit(Long id, BigDecimal amount);

    /** Refund credit back to the merchant (used when an order is cancelled). */
    MerchantDTO refundCredit(Long id, BigDecimal amount);

    /** Add credit to the merchant after a payment provider confirms a top-up charge. */
    MerchantDTO topUpCredit(Long id, BigDecimal amount);

    /**
     * Switch the merchant's membership tier ({@code SILVER}, {@code GOLD} or {@code UNLIMITED PRO}).
     * The new tier immediately drives the restock discount multiplier on subsequent orders.
     */
    MerchantDTO updateTier(Long id, String tier);
}
