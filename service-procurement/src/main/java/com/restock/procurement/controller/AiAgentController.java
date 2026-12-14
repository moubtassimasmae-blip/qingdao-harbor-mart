package com.restock.procurement.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.restock.common.dto.AiChatRequest;
import com.restock.common.dto.AiChatResponse;
import com.restock.common.exception.BizException;
import com.restock.common.result.Result;
import com.restock.procurement.service.AiAgentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI Restock Advisor endpoint. Reachable through the gateway as
 * {@code POST http://localhost:7000/api/procurement/ai-agent/chat} (JWT enforced by the gateway).
 *
 * <p>Protected by Alibaba Sentinel: {@code blockHandler} returns 429 on QPS overflow and
 * {@code fallback} returns 503 on unexpected agent failures. {@link BizException} is ignored so
 * input validation still surfaces as a clean 4xx response.</p>
 */
@RestController
@RequestMapping("/api/procurement/ai-agent")
public class AiAgentController {

    private final AiAgentService aiAgentService;

    public AiAgentController(AiAgentService aiAgentService) {
        this.aiAgentService = aiAgentService;
    }

    @PostMapping("/chat")
    @SentinelResource(value = "aiAgentChat",
            blockHandler = "aiAgentBlockHandler",
            fallback = "aiAgentFallback",
            exceptionsToIgnore = BizException.class)
    public Result<AiChatResponse> chat(@RequestBody AiChatRequest request) {
        return Result.success(aiAgentService.chat(request));
    }

    /** QPS throttling for the AI endpoint. */
    public Result<AiChatResponse> aiAgentBlockHandler(AiChatRequest request, BlockException ex) {
        return Result.fail(429, "AI Restock Advisor is throttled by Sentinel (QPS limit exceeded). Please retry shortly.");
    }

    /** Degradation when the agent or a downstream service call fails. */
    public Result<AiChatResponse> aiAgentFallback(AiChatRequest request, Throwable throwable) {
        return Result.fail(503, "AI Restock Advisor is temporarily unavailable, request degraded: "
                + rootMessage(throwable));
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
