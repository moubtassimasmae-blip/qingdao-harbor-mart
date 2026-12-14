package com.restock.procurement.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.restock.common.dto.MerchantDTO;
import com.restock.common.dto.OrderEventVO;
import com.restock.common.dto.ProductDTO;
import com.restock.common.dto.RestockOrderAggregateVO;
import com.restock.common.dto.RestockRequestDTO;
import com.restock.common.exception.BizException;
import com.restock.common.result.Result;
import com.restock.procurement.entity.RestockOrder;
import com.restock.procurement.entity.RestockOrderEvent;
import com.restock.procurement.feign.MerchantClient;
import com.restock.procurement.feign.WarehouseClient;
import com.restock.procurement.mapper.RestockOrderEventMapper;
import com.restock.procurement.mapper.RestockOrderMapper;
import com.restock.procurement.service.ProcurementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class ProcurementServiceImpl implements ProcurementService {

    private static final Logger log = LoggerFactory.getLogger(ProcurementServiceImpl.class);

    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_DISPATCHED = "DISPATCHED";
    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final int MERCHANT_STATUS_ACTIVE = 1;
    private static final DateTimeFormatter ORDER_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** Lifecycle / audit event types. */
    private static final String EVENT_CREATED_APPROVED = "CREATED_APPROVED";
    private static final String EVENT_DISPATCHED = "DISPATCHED";
    private static final String EVENT_CANCELLED_REFUNDED = "CANCELLED_REFUNDED";

    /**
     * Window (seconds) used to bucket derived idempotency keys when a client does not send an
     * explicit {@code Idempotency-Key}. Identical requests within the same bucket are treated as
     * a single logical operation, so a retry does not create a duplicate order.
     */
    private static final long IDEMPOTENCY_WINDOW_SECONDS = 30;

    private final RestockOrderMapper orderMapper;
    private final RestockOrderEventMapper eventMapper;
    private final MerchantClient merchantClient;
    private final WarehouseClient warehouseClient;

    public ProcurementServiceImpl(RestockOrderMapper orderMapper,
                                  RestockOrderEventMapper eventMapper,
                                  MerchantClient merchantClient,
                                  WarehouseClient warehouseClient) {
        this.orderMapper = orderMapper;
        this.eventMapper = eventMapper;
        this.merchantClient = merchantClient;
        this.warehouseClient = warehouseClient;
    }

    @Override
    public RestockOrderAggregateVO restock(RestockRequestDTO request, String idempotencyKey) {
        validateRequest(request);

        // 0) Idempotency guard: a retried request must not create a second order or
        //    re-deduct stock / credit. Return the original order instead.
        String key = resolveIdempotencyKey(request, idempotencyKey);
        RestockOrder existing = findByIdempotencyKey(key);
        if (existing != null) {
            log.info("Idempotent replay for key '{}' -> existing order {}", key, existing.getOrderNo());
            return buildAggregate(existing,
                    safeMerchant(existing.getMerchantId()), safeProduct(existing.getProductId()), true);
        }

        // 1) Fetch merchant and verify it is active
        MerchantDTO merchant = unwrap(merchantClient.getMerchant(request.getMerchantId()));
        if (merchant.getStatus() == null || merchant.getStatus() != MERCHANT_STATUS_ACTIVE) {
            throw new BizException(400, "Merchant account is not active");
        }

        // 2) Fetch product and verify MOQ + stock
        ProductDTO product = unwrap(warehouseClient.getProduct(request.getProductId()));
        int quantity = request.getQuantity();
        if (product.getMinOrderQty() != null && quantity < product.getMinOrderQty()) {
            throw new BizException(400, "Quantity " + quantity
                    + " is below the minimum order quantity " + product.getMinOrderQty());
        }
        if (product.getAvailableStock() == null || product.getAvailableStock() < quantity) {
            throw new BizException(400, "Insufficient warehouse stock");
        }

        // 3) Pricing: wholesalePrice * quantity * tierDiscount * promoRate, then credit check
        BigDecimal tierDiscount = tierDiscount(merchant.getTier());
        BigDecimal promoRate = product.getPromoRate() == null ? BigDecimal.ONE : product.getPromoRate();
        BigDecimal unitPrice = product.getWholesalePrice()
                .multiply(tierDiscount)
                .multiply(promoRate)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = unitPrice.multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);
        if (merchant.getCreditBalance() == null || merchant.getCreditBalance().compareTo(totalAmount) < 0) {
            throw new BizException(400, "Insufficient credit balance for total amount " + totalAmount);
        }

        // 4) Cross-service mutation wrapped in a compensating transaction. If a later step fails
        //    (credit deduction or order persistence) the already-applied stock deduction - and any
        //    credit deduction - is rolled back so no partial state is left behind.
        boolean stockDeducted = false;
        boolean creditDeducted = false;
        try {
            ProductDTO deducted = unwrap(warehouseClient.deductStock(product.getId(), quantity));
            stockDeducted = true;

            unwrap(merchantClient.deductCredit(merchant.getId(), totalAmount));
            creditDeducted = true;

            // 5) Persist the APPROVED order
            RestockOrder order = new RestockOrder();
            order.setOrderNo(generateOrderNo());
            order.setMerchantId(merchant.getId());
            order.setProductId(product.getId());
            order.setQuantity(quantity);
            order.setUnitPrice(unitPrice);
            order.setTotalAmount(totalAmount);
            order.setOrderStatus(STATUS_APPROVED);
            order.setWarehouseNode(deducted.getServedByPort() == null ? null : String.valueOf(deducted.getServedByPort()));
            order.setIdempotencyKey(key);
            order.setCreatedAt(LocalDateTime.now());
            orderMapper.insert(order);

            recordEvent(order.getId(), EVENT_CREATED_APPROVED, STATUS_APPROVED, order.getWarehouseNode(),
                    "Restock approved: " + quantity + " x " + product.getSkuCode()
                            + " for " + totalAmount + " (node " + order.getWarehouseNode() + ")");

            return buildAggregate(order, merchant, product, false);
        } catch (RuntimeException ex) {
            compensate(stockDeducted, creditDeducted, product.getId(), quantity, merchant.getId(), totalAmount);

            // Concurrency safety: if another thread won the race for the same idempotency key,
            // return that order instead of surfacing a failure (our own deductions were rolled back).
            RestockOrder winner = findByIdempotencyKey(key);
            if (winner != null) {
                log.info("Concurrent idempotent request for key '{}' resolved to order {}", key, winner.getOrderNo());
                return buildAggregate(winner,
                        safeMerchant(winner.getMerchantId()), safeProduct(winner.getProductId()), true);
            }
            throw new BizException(500, "Restock failed and was rolled back: " + rootMessage(ex));
        }
    }

    @Override
    public List<RestockOrderAggregateVO> listOrders() {
        List<RestockOrder> orders = orderMapper.selectList(
                new QueryWrapper<RestockOrder>().orderByDesc("id"));
        if (orders.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> orderIds = orders.stream().map(RestockOrder::getId).collect(Collectors.toList());
        Map<Long, List<OrderEventVO>> eventsByOrder = loadEventsForOrders(orderIds);

        List<RestockOrderAggregateVO> result = new ArrayList<>(orders.size());
        for (RestockOrder order : orders) {
            RestockOrderAggregateVO vo = buildAggregate(order,
                    safeMerchant(order.getMerchantId()), safeProduct(order.getProductId()), false);
            vo.setEvents(eventsByOrder.getOrDefault(order.getId(), List.of()));
            result.add(vo);
        }
        return result;
    }

    @Override
    public RestockOrderAggregateVO dispatch(Long id) {
        RestockOrder order = requireOrder(id);
        if (!STATUS_APPROVED.equals(order.getOrderStatus())) {
            throw new BizException(400, "Only APPROVED orders can be dispatched, current status: "
                    + order.getOrderStatus());
        }
        order.setOrderStatus(STATUS_DISPATCHED);
        orderMapper.updateById(order);

        recordEvent(order.getId(), EVENT_DISPATCHED, STATUS_DISPATCHED, order.getWarehouseNode(),
                "Order dispatched from warehouse node " + order.getWarehouseNode());

        return buildAggregate(order, safeMerchant(order.getMerchantId()), safeProduct(order.getProductId()), false);
    }

    @Override
    public RestockOrderAggregateVO cancel(Long id) {
        RestockOrder order = requireOrder(id);
        if (!STATUS_APPROVED.equals(order.getOrderStatus())) {
            throw new BizException(400, "Only APPROVED orders can be cancelled, current status: "
                    + order.getOrderStatus());
        }
        // Roll back external state before marking the order cancelled
        unwrap(warehouseClient.restoreStock(order.getProductId(), order.getQuantity()));
        unwrap(merchantClient.refundCredit(order.getMerchantId(), order.getTotalAmount()));
        order.setOrderStatus(STATUS_CANCELLED);
        orderMapper.updateById(order);

        recordEvent(order.getId(), EVENT_CANCELLED_REFUNDED, STATUS_CANCELLED, order.getWarehouseNode(),
                "Order cancelled: stock restored and credit refunded (" + order.getTotalAmount() + ")");

        return buildAggregate(order, safeMerchant(order.getMerchantId()), safeProduct(order.getProductId()), false);
    }

    // ---------------------------------------------------------------------------------------------
    // Idempotency
    // ---------------------------------------------------------------------------------------------

    /**
     * Resolve the idempotency key for a restock request: the client-supplied header when present,
     * otherwise a deterministic fingerprint of the request content bucketed by a short time window.
     */
    private String resolveIdempotencyKey(RestockRequestDTO request, String idempotencyKey) {
        if (StringUtils.hasText(idempotencyKey)) {
            return idempotencyKey.trim();
        }
        String fingerprint = request.getMerchantId() + ":" + request.getProductId() + ":" + request.getQuantity();
        long bucket = Instant.now().getEpochSecond() / IDEMPOTENCY_WINDOW_SECONDS;
        return "auto:" + sha256Hex(fingerprint) + ":" + bucket;
    }

    private RestockOrder findByIdempotencyKey(String key) {
        if (!StringUtils.hasText(key)) {
            return null;
        }
        return orderMapper.selectOne(new QueryWrapper<RestockOrder>().eq("idempotency_key", key));
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is always available on a standard JDK; fall back to the raw value.
            return Integer.toHexString(value.hashCode());
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Compensating rollback
    // ---------------------------------------------------------------------------------------------

    /** Best-effort rollback of the stock / credit already applied for a failed restock attempt. */
    private void compensate(boolean stockDeducted, boolean creditDeducted,
                            Long productId, Integer quantity, Long merchantId, BigDecimal totalAmount) {
        if (stockDeducted) {
            try {
                Result<ProductDTO> restored = warehouseClient.restoreStock(productId, quantity);
                if (restored == null || !restored.isSuccess()) {
                    log.error("Compensation: stock restore for product {} qty {} returned {}", productId, quantity, restored);
                } else {
                    log.warn("Compensation: restored {} unit(s) of product {} after a failed restock", quantity, productId);
                }
            } catch (Exception e) {
                log.error("Compensation: stock restore failed for product {} qty {}", productId, quantity, e);
            }
        }
        if (creditDeducted) {
            try {
                Result<MerchantDTO> refunded = merchantClient.refundCredit(merchantId, totalAmount);
                if (refunded == null || !refunded.isSuccess()) {
                    log.error("Compensation: credit refund for merchant {} amount {} returned {}", merchantId, totalAmount, refunded);
                } else {
                    log.warn("Compensation: refunded {} to merchant {} after a failed restock", totalAmount, merchantId);
                }
            } catch (Exception e) {
                log.error("Compensation: credit refund failed for merchant {} amount {}", merchantId, totalAmount, e);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Audit events
    // ---------------------------------------------------------------------------------------------

    private void recordEvent(Long orderId, String eventType, String status, String warehouseNode, String detail) {
        RestockOrderEvent event = new RestockOrderEvent();
        event.setOrderId(orderId);
        event.setEventType(eventType);
        event.setOrderStatus(status);
        event.setWarehouseNode(warehouseNode);
        event.setDetail(detail);
        event.setCreatedAt(LocalDateTime.now());
        eventMapper.insert(event);
    }

    private List<OrderEventVO> loadEvents(Long orderId) {
        return eventMapper.selectList(new QueryWrapper<RestockOrderEvent>()
                        .eq("order_id", orderId)
                        .orderByAsc("id"))
                .stream()
                .map(this::toEventVO)
                .collect(Collectors.toList());
    }

    private Map<Long, List<OrderEventVO>> loadEventsForOrders(List<Long> orderIds) {
        return eventMapper.selectList(new QueryWrapper<RestockOrderEvent>()
                        .in("order_id", orderIds)
                        .orderByAsc("id"))
                .stream()
                .collect(Collectors.groupingBy(RestockOrderEvent::getOrderId,
                        LinkedHashMap::new,
                        Collectors.mapping(this::toEventVO, Collectors.toList())));
    }

    private OrderEventVO toEventVO(RestockOrderEvent event) {
        OrderEventVO vo = new OrderEventVO();
        vo.setEventType(event.getEventType());
        vo.setStatus(event.getOrderStatus());
        vo.setWarehouseNode(event.getWarehouseNode());
        vo.setDetail(event.getDetail());
        vo.setCreatedAt(event.getCreatedAt());
        return vo;
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private void validateRequest(RestockRequestDTO request) {
        if (request == null || request.getMerchantId() == null
                || request.getProductId() == null
                || request.getQuantity() == null || request.getQuantity() <= 0) {
            throw new BizException(400, "merchantId, productId and a positive quantity are required");
        }
    }

    /** SILVER = 5% off (0.95), GOLD = 10% off (0.90), UNLIMITED PRO = 18% off (0.82). */
    private BigDecimal tierDiscount(String tier) {
        if (tier == null) {
            return new BigDecimal("0.95");
        }
        return switch (tier.toUpperCase()) {
            case "GOLD" -> new BigDecimal("0.90");
            case "UNLIMITED PRO" -> new BigDecimal("0.82");
            default -> new BigDecimal("0.95");
        };
    }

    private String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(ORDER_NO_FORMAT);
        int random = ThreadLocalRandom.current().nextInt(1000, 10_000);
        return "RO" + timestamp + random;
    }

    private RestockOrder requireOrder(Long id) {
        if (id == null) {
            throw new BizException(400, "Order id is required");
        }
        RestockOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(404, "Restock order not found: " + id);
        }
        return order;
    }

    private MerchantDTO safeMerchant(Long id) {
        try {
            return unwrap(merchantClient.getMerchant(id));
        } catch (Exception e) {
            return null;
        }
    }

    private ProductDTO safeProduct(Long id) {
        try {
            return unwrap(warehouseClient.getProduct(id));
        } catch (Exception e) {
            return null;
        }
    }

    private <T> T unwrap(Result<T> result) {
        if (result == null) {
            throw new BizException(503, "No response from downstream service");
        }
        if (!result.isSuccess()) {
            throw new BizException(result.getCode(), result.getMsg());
        }
        return result.getData();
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

    private RestockOrderAggregateVO buildAggregate(RestockOrder order, MerchantDTO merchant,
                                                   ProductDTO product, boolean duplicate) {
        RestockOrderAggregateVO vo = new RestockOrderAggregateVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setQuantity(order.getQuantity());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setWarehouseNode(order.getWarehouseNode());
        vo.setMerchant(merchant);
        vo.setProduct(product);
        vo.setCreatedAt(order.getCreatedAt());
        vo.setDuplicate(duplicate);
        vo.setEvents(loadEvents(order.getId()));
        return vo;
    }
}
