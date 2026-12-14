package com.restock.merchant.controller;

import com.restock.common.dto.MerchantDTO;
import com.restock.common.result.Result;
import com.restock.merchant.dto.LoginRequest;
import com.restock.merchant.dto.LoginResponse;
import com.restock.merchant.service.MerchantService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * Merchant provider endpoints.
 * Mapped under both {@code /merchant} and {@code /api/merchant} so that the
 * gateway can expose a clean {@code /api/**} prefix while direct calls still work.
 */
@RestController
@RequestMapping({"/merchant", "/api/merchant"})
public class MerchantController {

    private final MerchantService merchantService;

    public MerchantController(MerchantService merchantService) {
        this.merchantService = merchantService;
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        return Result.success(merchantService.login(request.getUsername(), request.getPassword()));
    }

    @GetMapping("/{id}")
    public Result<MerchantDTO> getById(@PathVariable("id") Long id) {
        return Result.success(merchantService.getById(id));
    }

    @PutMapping("/{id}/deduct-credit")
    public Result<MerchantDTO> deductCredit(@PathVariable("id") Long id,
                                            @RequestParam("amount") BigDecimal amount) {
        return Result.success(merchantService.deductCredit(id, amount));
    }

    @PutMapping("/{id}/refund-credit")
    public Result<MerchantDTO> refundCredit(@PathVariable("id") Long id,
                                            @RequestParam("amount") BigDecimal amount) {
        return Result.success(merchantService.refundCredit(id, amount));
    }

    /** Switch the merchant's membership tier (SILVER / GOLD / UNLIMITED PRO). */
    @PutMapping("/{id}/tier")
    public Result<MerchantDTO> updateTier(@PathVariable("id") Long id,
                                          @RequestParam("tier") String tier) {
        return Result.success(merchantService.updateTier(id, tier));
    }
}
