package com.restock.procurement.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.restock.common.dto.RestockOrderAggregateVO;
import com.restock.common.dto.RestockRequestDTO;
import com.restock.common.exception.BizException;
import com.restock.common.result.Result;
import com.restock.procurement.service.ProcurementService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Procurement consumer endpoints. Orchestrates the merchant and warehouse
 * services over OpenFeign to create and manage restock orders.
 *
 * <p>Restock order placement is protected by Alibaba Sentinel:
 * {@code blockHandler} handles QPS throttling while {@code fallback} provides
 * graceful degradation when a downstream supplier / warehouse call fails.
 * {@link BizException} (business validation) is ignored so those still surface
 * as clear 4xx business responses instead of being treated as a degradation.</p>
 */
@RestController
@RequestMapping("/api/procurement")
public class ProcurementController {

    private final ProcurementService procurementService;

    public ProcurementController(ProcurementService procurementService) {
        this.procurementService = procurementService;
    }

    @PostMapping("/restock")
    @SentinelResource(value = "restockOrder",
            blockHandler = "restockBlockHandler",
            fallback = "restockFallback",
            exceptionsToIgnore = BizException.class)
    public Result<RestockOrderAggregateVO> restock(
            @RequestBody RestockRequestDTO request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return Result.success(procurementService.restock(request, idempotencyKey));
    }

    /** QPS throttling: invoked by Sentinel when the restock resource exceeds its flow limit. */
    public Result<RestockOrderAggregateVO> restockBlockHandler(RestockRequestDTO request,
                                                               String idempotencyKey,
                                                               BlockException ex) {
        return Result.fail(429, "Restock request is throttled by Sentinel (QPS limit exceeded). Please retry shortly.");
    }

    /** Degradation: invoked when a downstream supplier / warehouse call fails. */
    public Result<RestockOrderAggregateVO> restockFallback(RestockRequestDTO request,
                                                           String idempotencyKey,
                                                           Throwable throwable) {
        return Result.fail(503, "Supplier or warehouse is unavailable, restock was degraded: "
                + rootMessage(throwable));
    }

    @GetMapping("/orders")
    public Result<List<RestockOrderAggregateVO>> orders() {
        return Result.success(procurementService.listOrders());
    }

    @PutMapping("/restock/{id}/dispatch")
    public Result<RestockOrderAggregateVO> dispatch(@PathVariable("id") Long id) {
        return Result.success(procurementService.dispatch(id));
    }

    @PutMapping("/restock/{id}/cancel")
    public Result<RestockOrderAggregateVO> cancel(@PathVariable("id") Long id) {
        return Result.success(procurementService.cancel(id));
    }

    /**
     * Sentinel degrade demo endpoint. Call with {@code ?fail=true} to simulate a downstream
     * supplier outage and observe the {@code fallback}; repeated rapid calls hit the
     * {@code blockHandler} once the QPS flow rule is exceeded.
     */
    @GetMapping("/degrade/test")
    @SentinelResource(value = "restockDegradeTest",
            blockHandler = "degradeTestBlockHandler",
            fallback = "degradeTestFallback")
    public Result<String> degradeTest(@RequestParam(name = "fail", defaultValue = "false") boolean fail) {
        if (fail) {
            throw new IllegalStateException("Simulated supplier outage");
        }
        return Result.success("procurement degrade test passed");
    }

    public Result<String> degradeTestBlockHandler(boolean fail, BlockException ex) {
        return Result.fail(429, "Degrade test throttled by Sentinel (QPS limit exceeded).");
    }

    public Result<String> degradeTestFallback(boolean fail, Throwable throwable) {
        return Result.fail(503, "Degrade test fell back after downstream failure: " + rootMessage(throwable));
    }

    private static String rootMessage(Throwable throwable) {
        if (throwable == null) {
            return "unknown error";
        }
        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
    }
}
