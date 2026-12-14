package com.restock.procurement.feign;

import com.restock.common.dto.MerchantDTO;
import com.restock.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

/**
 * Declarative client for the merchant service (resolved through Nacos discovery).
 */
@FeignClient(name = "service-merchant")
public interface MerchantClient {

    @GetMapping("/api/merchant/{id}")
    Result<MerchantDTO> getMerchant(@PathVariable("id") Long id);

    @PutMapping("/api/merchant/{id}/deduct-credit")
    Result<MerchantDTO> deductCredit(@PathVariable("id") Long id,
                                     @RequestParam("amount") BigDecimal amount);

    @PutMapping("/api/merchant/{id}/refund-credit")
    Result<MerchantDTO> refundCredit(@PathVariable("id") Long id,
                                     @RequestParam("amount") BigDecimal amount);
}
