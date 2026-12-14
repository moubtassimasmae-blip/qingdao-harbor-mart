package com.restock.common.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * Request payload for the AI Restock Advisor agent
 * ({@code POST /api/procurement/ai-agent/chat}).
 */
@Data
public class AiChatRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Store / merchant the conversation is scoped to. */
    private Long merchantId;

    /** Free-form natural-language prompt, e.g. "Restock 10 units of SKU-1001". */
    private String message;

    /**
     * Preferred answer language: one of {@code en}, {@code zh-CN}, {@code zh-HK}, {@code ar},
     * {@code fr}, {@code ko}, {@code es}. Defaults to {@code en} when absent or unsupported.
     */
    private String locale;
}
