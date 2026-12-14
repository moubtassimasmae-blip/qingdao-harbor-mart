package com.restock.procurement.service;

import com.restock.common.dto.RestockOrderAggregateVO;
import com.restock.common.dto.RestockRequestDTO;

import java.util.List;

public interface ProcurementService {

    /**
     * Orchestrate a new restock order across the merchant and warehouse services.
     *
     * @param idempotencyKey client-supplied {@code Idempotency-Key} header value; when blank a
     *                       deterministic request fingerprint is derived so retries are still
     *                       de-duplicated. A retried key returns the original order without
     *                       re-deducting stock or credit.
     */
    RestockOrderAggregateVO restock(RestockRequestDTO request, String idempotencyKey);

    /** List all restock orders enriched with merchant and product details. */
    List<RestockOrderAggregateVO> listOrders();

    /** APPROVED -> DISPATCHED. */
    RestockOrderAggregateVO dispatch(Long id);

    /** APPROVED -> CANCELLED, refunding credit and restoring stock. */
    RestockOrderAggregateVO cancel(Long id);
}
