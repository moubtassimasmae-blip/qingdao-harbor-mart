package com.restock.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Response of the AI Restock Advisor agent: a natural-language reply plus the
 * structured reasoning / tool trace the agent executed.
 */
@Data
public class AiChatResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** {@code LLM} when an external model answered, {@code FALLBACK} for the built-in planner. */
    private String mode;

    /** Model identifier, or {@code builtin-smart-fallback}. */
    private String model;

    /** Answer language actually used (echoes the request locale, normalised). */
    private String locale;

    /** Natural-language answer shown in the chat stream. */
    private String reply;

    /** Ordered tool / microservice calls performed while answering. */
    private List<AiToolCallVO> toolTrace = new ArrayList<>();

    /** True when the agent mutated state (created or cancelled a restock order). */
    private boolean mutated;

    /** {@code CREATE_ORDER} / {@code CANCEL_ORDER} / {@code NONE}. */
    private String action = "NONE";

    /** Order number produced by a create / cancel action, when applicable. */
    private String orderNo;

    /** True when a create action was de-duplicated by idempotency (no new order). */
    private boolean duplicate;

    /** Suggested follow-up prompts for the copilot UI. */
    private List<String> suggestions = new ArrayList<>();
}
