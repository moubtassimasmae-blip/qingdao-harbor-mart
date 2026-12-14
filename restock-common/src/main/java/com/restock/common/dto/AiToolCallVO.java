package com.restock.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * A single tool invocation recorded by the AI Restock Advisor so the UI can render
 * an expandable "Tool Call Trace" (which microservice / tool the agent touched).
 */
@Data
public class AiToolCallVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Tool name, e.g. {@code get_store_and_catalog} / {@code create_restock_order}. */
    private String tool;

    /** Microservice(s) the tool reached, e.g. {@code service-warehouse}. */
    private String service;

    /** {@code OK} or {@code FAIL}. */
    private String status;

    /** One-line human-readable summary of what the tool returned. */
    private String summary;

    /** Optional structured detail (compact JSON-ish string). */
    private String detail;

    /** Wall-clock duration of the tool execution in milliseconds. */
    private long durationMs;

    private LocalDateTime at;
}
