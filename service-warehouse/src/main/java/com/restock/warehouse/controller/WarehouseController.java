package com.restock.warehouse.controller;

import com.restock.common.dto.ProductDTO;
import com.restock.common.result.Result;
import com.restock.warehouse.service.WarehouseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Warehouse provider endpoints.
 * Mapped under both {@code /warehouse} and {@code /api/warehouse}.
 */
@RestController
@RequestMapping({"/warehouse", "/api/warehouse"})
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @GetMapping("/product/{id}")
    public Result<ProductDTO> getProduct(@PathVariable("id") Long id) {
        return Result.success(warehouseService.getProduct(id));
    }

    @GetMapping("/products")
    public Result<List<ProductDTO>> listProducts() {
        return Result.success(warehouseService.listProducts());
    }

    @PutMapping("/product/{id}/deduct")
    public Result<ProductDTO> deductStock(@PathVariable("id") Long id,
                                          @RequestParam("quantity") Integer quantity) {
        return Result.success(warehouseService.deductStock(id, quantity));
    }

    @PutMapping("/product/{id}/restore")
    public Result<ProductDTO> restoreStock(@PathVariable("id") Long id,
                                           @RequestParam("quantity") Integer quantity) {
        return Result.success(warehouseService.restoreStock(id, quantity));
    }

    /**
     * Load-balancing demo endpoint: reports which warehouse instance (port) served the request,
     * so repeated calls through OpenFeign / LoadBalancer alternate between 8081 and 8082.
     */
    @GetMapping("/lb/port")
    public Result<Map<String, Object>> lbPort() {
        Integer port = warehouseService.getServedByPort();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", "service-warehouse");
        data.put("servedByPort", port);
        data.put("warehouseNode", String.valueOf(port));
        data.put("promoRate", warehouseService.getPromoRate());
        return Result.success(data);
    }
}
