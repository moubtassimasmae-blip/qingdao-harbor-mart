package com.restock.procurement.feign;

import com.restock.common.dto.ProductDTO;
import com.restock.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Declarative client for the warehouse service (resolved through Nacos discovery).
 */
@FeignClient(name = "service-warehouse")
public interface WarehouseClient {

    @GetMapping("/api/warehouse/product/{id}")
    Result<ProductDTO> getProduct(@PathVariable("id") Long id);

    /** Full bulk catalog (with MOQ, available stock and the active promo rate) for the AI agent. */
    @GetMapping("/api/warehouse/products")
    Result<List<ProductDTO>> listProducts();

    @PutMapping("/api/warehouse/product/{id}/deduct")
    Result<ProductDTO> deductStock(@PathVariable("id") Long id,
                                   @RequestParam("quantity") Integer quantity);

    @PutMapping("/api/warehouse/product/{id}/restore")
    Result<ProductDTO> restoreStock(@PathVariable("id") Long id,
                                    @RequestParam("quantity") Integer quantity);
}
