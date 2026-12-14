package com.restock.merchant.controller;

import com.restock.common.result.Result;
import com.restock.merchant.dto.CreatePaymentIntentRequest;
import com.restock.merchant.dto.PaymentIntentVO;
import com.restock.merchant.dto.ProviderStatusVO;
import com.restock.merchant.service.PaymentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Live payment endpoints (credit top-ups).
 *
 * <p>Mapped under both {@code /payment} and {@code /api/payment} so the gateway
 * can expose a clean {@code /api/**} prefix while direct calls still work -
 * mirroring the convention used by the merchant endpoints.</p>
 */
@RestController
@RequestMapping({"/payment", "/api/payment"})
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** Live configuration status of every supported provider. */
    @GetMapping("/providers")
    public Result<List<ProviderStatusVO>> providers() {
        return Result.success(paymentService.listProviders());
    }

    /** Open a payment intent with a live provider. */
    @PostMapping("/intents")
    public Result<PaymentIntentVO> createIntent(@RequestBody CreatePaymentIntentRequest request) {
        return Result.success(paymentService.createIntent(request));
    }

    /** Fetch a previously created intent (poll for a QR / redirect settlement). */
    @GetMapping("/intents/{intentNo}")
    public Result<PaymentIntentVO> getIntent(@PathVariable("intentNo") String intentNo) {
        return Result.success(paymentService.getIntent(intentNo));
    }

    /**
     * Settle an intent from a provider callback. The body is the raw callback
     * payload and the {@code X-Pay-Signature} header must match; credit is added
     * only after this verification succeeds.
     */
    @PostMapping("/intents/{intentNo}/confirm")
    public Result<PaymentIntentVO> confirmIntent(@PathVariable("intentNo") String intentNo,
                                                 @RequestBody(required = false) String rawBody,
                                                 @RequestHeader(value = "X-Pay-Signature", required = false) String signature) {
        return Result.success(paymentService.confirmIntent(intentNo, rawBody, signature));
    }
}
