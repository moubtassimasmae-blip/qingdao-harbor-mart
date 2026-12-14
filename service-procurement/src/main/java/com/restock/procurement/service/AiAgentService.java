package com.restock.procurement.service;

import com.restock.common.dto.AiChatRequest;
import com.restock.common.dto.AiChatResponse;

/**
 * AI Restock Advisor agent.
 *
 * <p>The agent gathers live context from {@code service-merchant} (store profile, tier, credit),
 * {@code service-warehouse} (bulk catalog, MOQ, stock, active promo) and {@code service-procurement}
 * (recent orders) over OpenFeign, then answers a natural-language prompt using tool-calling.</p>
 *
 * <p>Two execution modes are supported:</p>
 * <ul>
 *   <li><b>LLM-backed</b> when {@code AI_API_KEY} is configured — an OpenAI-compatible chat
 *       completions call with function/tool definitions.</li>
 *   <li><b>Built-in Smart Fallback</b> otherwise — a deterministic planner that parses the prompt
 *       and executes the same real internal tool calls.</li>
 * </ul>
 *
 * <p>Both modes return the natural-language reply plus a structured tool trace, and inherit
 * idempotency &amp; compensating rollback by delegating mutations to {@link ProcurementService}.</p>
 */
public interface AiAgentService {

    /** Answer a single chat turn for the given merchant / store. */
    AiChatResponse chat(AiChatRequest request);
}
