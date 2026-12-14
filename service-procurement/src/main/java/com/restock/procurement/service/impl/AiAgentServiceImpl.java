package com.restock.procurement.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.restock.common.dto.AiChatRequest;
import com.restock.common.dto.AiChatResponse;
import com.restock.common.dto.AiToolCallVO;
import com.restock.common.dto.MerchantDTO;
import com.restock.common.dto.ProductDTO;
import com.restock.common.dto.RestockOrderAggregateVO;
import com.restock.common.dto.RestockRequestDTO;
import com.restock.common.exception.BizException;
import com.restock.common.result.Result;
import com.restock.procurement.feign.MerchantClient;
import com.restock.procurement.feign.WarehouseClient;
import com.restock.procurement.i18n.AiMessages;
import com.restock.procurement.service.AiAgentService;
import com.restock.procurement.service.ProcurementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Default {@link AiAgentService} implementation.
 *
 * <p>Context is gathered live over OpenFeign from {@code service-merchant}, {@code service-warehouse}
 * and {@code service-procurement}. Answers are produced either by an OpenAI-compatible LLM with
 * tool-calling (when {@code AI_API_KEY} is set) or by the built-in deterministic planner.</p>
 *
 * <p>Both modes answer in the language requested via {@link AiChatRequest#getLocale()}; replies,
 * tool-trace summaries and quick-prompt suggestions are localised through {@link AiMessages}.</p>
 */
@Service
public class AiAgentServiceImpl implements AiAgentService {

    private static final Logger log = LoggerFactory.getLogger(AiAgentServiceImpl.class);

    // Tool names (must match the function definitions advertised to the LLM).
    private static final String TOOL_STORE_CATALOG = "get_store_and_catalog";
    private static final String TOOL_QUOTE = "calculate_restock_quote";
    private static final String TOOL_CREATE = "create_restock_order";
    private static final String TOOL_CANCEL = "cancel_restock_order";

    private static final String SVC_MERCHANT = "service-merchant";
    private static final String SVC_WAREHOUSE = "service-warehouse";
    private static final String SVC_PROCUREMENT = "service-procurement";

    private static final String STATUS_APPROVED = "APPROVED";
    private static final String API_KEY_PLACEHOLDER = "builtin-smart-fallback";

    private static final Pattern SKU_PATTERN = Pattern.compile("(?i)sku[-\\s]?(\\d+)");
    private static final Pattern INT_PATTERN = Pattern.compile("(\\d+)");

    // Intent keywords across the supported languages so the built-in fallback understands the
    // localised quick-prompt chips as well as English phrasing.
    private static final String[] CANCEL_WORDS = {
            "cancel", "取消", "إلغاء", "لغِ", "annul", "annuler", "취소", "anular", "cancela"};
    private static final String[] CREATE_WORDS = {
            "restock", "reorder", "re-order", "buy", "purchase", "replenish", "top up", "order ",
            "补货", "補貨", "下单", "下單", "购买", "采购", "採購",
            "أعد تعبئة", "اطلب", "réapprovision", "reapprovision", "재입고", "주문",
            "reabastec", "pide ", "pedido"};
    private static final String[] QUOTE_WORDS = {
            "quote", "price", "cost", "how much", "estimate", "worth",
            "报价", "報價", "价格", "價格", "سعر", "devis", "prix", "견적", "cotiz", "precio"};
    private static final String[] SUMMARY_WORDS = {
            "summar", "recent order", "history", "my order", "orders",
            "汇总", "彙總", "订单", "訂單", "لخّص", "ملخص", "résum", "resum", "요약"};

    private final ProcurementService procurementService;
    private final MerchantClient merchantClient;
    private final WarehouseClient warehouseClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate;

    /** When present the agent answers through an OpenAI-compatible chat completions endpoint. */
    @Value("${AI_API_KEY:}")
    private String aiApiKey;
    @Value("${AI_BASE_URL:https://api.openai.com/v1}")
    private String aiBaseUrl;
    @Value("${AI_MODEL:gpt-4o-mini}")
    private String aiModel;

    public AiAgentServiceImpl(ProcurementService procurementService,
                              MerchantClient merchantClient,
                              WarehouseClient warehouseClient) {
        this.procurementService = procurementService;
        this.merchantClient = merchantClient;
        this.warehouseClient = warehouseClient;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(8000);
        factory.setReadTimeout(20000);
        this.restTemplate = new RestTemplate(factory);
    }

    // ---------------------------------------------------------------------------------------------
    // Entry point
    // ---------------------------------------------------------------------------------------------

    @Override
    public AiChatResponse chat(AiChatRequest request) {
        if (request == null || request.getMerchantId() == null) {
            throw new BizException(400, "merchantId is required");
        }
        if (!StringUtils.hasText(request.getMessage())) {
            throw new BizException(400, "message is required");
        }

        String locale = AiMessages.normalize(request.getLocale());
        List<AiToolCallVO> trace = new ArrayList<>();
        AgentState state = new AgentState();
        boolean llmConfigured = StringUtils.hasText(aiApiKey);

        AiChatResponse response;
        String mode;
        String model;
        if (llmConfigured) {
            try {
                response = chatWithLlm(request, locale, trace, state);
                mode = "LLM";
                model = aiModel;
            } catch (Exception ex) {
                log.warn("LLM mode failed ({}), degrading to built-in smart fallback", ex.getMessage());
                response = planWithFallback(request, locale, trace, state);
                mode = "FALLBACK";
                model = API_KEY_PLACEHOLDER;
            }
        } else {
            response = planWithFallback(request, locale, trace, state);
            mode = "FALLBACK";
            model = API_KEY_PLACEHOLDER;
        }

        response.setMode(mode);
        response.setModel(model);
        response.setLocale(locale);
        response.setToolTrace(trace);
        return response;
    }

    // ---------------------------------------------------------------------------------------------
    // Built-in Smart Fallback planner
    // ---------------------------------------------------------------------------------------------

    private AiChatResponse planWithFallback(AiChatRequest request, String locale,
                                            List<AiToolCallVO> trace, AgentState state) {
        String message = request.getMessage();
        String lower = message.toLowerCase(Locale.ROOT);
        Long merchantId = request.getMerchantId();

        String sku = extractSku(message);
        Integer quantity = extractQuantity(message);

        if (containsAny(lower, CANCEL_WORDS)) {
            return handleCancel(merchantId, locale, trace, state);
        }
        if (containsAny(lower, CREATE_WORDS) && sku != null && quantity != null) {
            return handleCreate(merchantId, locale, sku, quantity, trace, state);
        }
        if (containsAny(lower, QUOTE_WORDS)) {
            return handleQuote(merchantId, locale, sku, quantity, trace, state);
        }
        if (containsAny(lower, SUMMARY_WORDS)) {
            return handleSummary(merchantId, locale, trace, state);
        }
        return handleRecommend(merchantId, locale, trace, state);
    }

    private AiChatResponse handleRecommend(Long merchantId, String locale,
                                           List<AiToolCallVO> trace, AgentState state) {
        Ctx ctx = loadContext(merchantId, locale, trace);
        List<ProductDTO> products = ctx.products;
        BigDecimal budget = ctx.merchant.getCreditBalance() == null ? BigDecimal.ZERO : ctx.merchant.getCreditBalance();

        // Most depleted *orderable* SKU first (lowest stock-to-MOQ ratio, enough stock to meet MOQ).
        ProductDTO candidate = products.stream()
                .filter(AiAgentServiceImpl::orderable)
                .min(Comparator.comparingDouble(p -> ratio(p.getAvailableStock(), p.getMinOrderQty())))
                .orElse(null);

        if (candidate == null) {
            return reply(locale, state, AiMessages.t(locale, "rec.none"), "NONE", null, false);
        }

        int moq = candidate.getMinOrderQty();
        BigDecimal unitPrice = unitPrice(candidate, ctx.merchant);
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(moq)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal affordableQty = unitPrice.signum() > 0
                ? budget.divide(unitPrice, 0, RoundingMode.FLOOR) : BigDecimal.ZERO;

        StringBuilder sb = new StringBuilder();
        sb.append(AiMessages.t(locale, "rec.header")).append("\n")
                .append(AiMessages.t(locale, "rec.store", ctx.merchant.getStoreName(),
                        ctx.merchant.getTier(), money(ctx.merchant.getCreditBalance()))).append("\n")
                .append(AiMessages.t(locale, "rec.promo", ctx.promoRate,
                        tierDiscount(ctx.merchant.getTier()))).append("\n")
                .append(AiMessages.t(locale, "rec.candidate", candidate.getSkuCode(),
                        candidate.getProductName(), candidate.getAvailableStock(), moq)).append("\n\n")
                .append(AiMessages.t(locale, "rec.reco", moq, candidate.getSkuCode(),
                        money(unitPrice), money(total)));

        if (affordableQty.compareTo(BigDecimal.valueOf(moq)) >= 0) {
            sb.append(AiMessages.t(locale, "rec.fits", affordableQty));
        } else {
            sb.append(AiMessages.t(locale, "rec.tight", affordableQty, moq));
        }

        return reply(locale, state, sb.toString(), "NONE", null, false);
    }

    private AiChatResponse handleQuote(Long merchantId, String locale, String sku, Integer quantity,
                                       List<AiToolCallVO> trace, AgentState state) {
        Ctx ctx = loadContext(merchantId, locale, trace);
        ProductDTO product = findBySku(ctx.products, sku);
        if (product == null) {
            return reply(locale, state, AiMessages.t(locale, "quote.needSku", skuList(ctx.products)),
                    "NONE", null, false);
        }
        int qty = quantity == null ? (product.getMinOrderQty() == null ? 1 : product.getMinOrderQty()) : quantity;
        Quote quote = quote(ctx.merchant, product, qty);
        recordTool(trace, TOOL_QUOTE, SVC_PROCUREMENT, true,
                AiMessages.t(locale, "trace.quote", qty, product.getSkuCode(), money(quote.total)),
                "unit=" + quote.unitPrice + ", tierDiscount=" + tierDiscount(ctx.merchant.getTier())
                        + ", promo=" + ctx.promoRate, 0L);

        StringBuilder sb = new StringBuilder();
        sb.append(AiMessages.t(locale, "quote.header", qty, product.getSkuCode(),
                        product.getProductName())).append("\n")
                .append(AiMessages.t(locale, "quote.list", money(product.getWholesalePrice()),
                        tierDiscount(ctx.merchant.getTier()), ctx.promoRate, money(quote.unitPrice))).append("\n")
                .append(AiMessages.t(locale, "quote.total", money(quote.total))).append("\n")
                .append(AiMessages.t(locale, "quote.stock", product.getMinOrderQty(),
                        product.getAvailableStock())).append("\n");
        if (qty < (product.getMinOrderQty() == null ? 1 : product.getMinOrderQty())) {
            sb.append(AiMessages.t(locale, "quote.belowMoq", product.getMinOrderQty()));
        } else if (quote.total.compareTo(nullToZero(ctx.merchant.getCreditBalance())) > 0) {
            sb.append(AiMessages.t(locale, "quote.exceed", money(ctx.merchant.getCreditBalance())));
        } else {
            sb.append(AiMessages.t(locale, "quote.within", money(ctx.merchant.getCreditBalance()),
                    qty, product.getSkuCode()));
        }
        return reply(locale, state, sb.toString(), "NONE", null, false);
    }

    private AiChatResponse handleCreate(Long merchantId, String locale, String sku, int quantity,
                                        List<AiToolCallVO> trace, AgentState state) {
        Ctx ctx = loadContext(merchantId, locale, trace);
        ProductDTO product = findBySku(ctx.products, sku);
        if (product == null) {
            return reply(locale, state, AiMessages.t(locale, "create.unknownSku", sku, skuList(ctx.products)),
                    "NONE", null, false);
        }
        // Compose the tool call result then delegate the real mutation to ProcurementService so
        // idempotency and compensating rollback are inherited.
        long started = System.currentTimeMillis();
        try {
            RestockRequestDTO req = new RestockRequestDTO();
            req.setMerchantId(merchantId);
            req.setProductId(product.getId());
            req.setQuantity(quantity);
            RestockOrderAggregateVO order = procurementService.restock(req, null);
            long dur = System.currentTimeMillis() - started;

            state.mutated = true;
            state.action = "CREATE_ORDER";
            state.orderNo = order.getOrderNo();
            state.duplicate = order.isDuplicate();

            recordTool(trace, TOOL_CREATE, SVC_PROCUREMENT, true,
                    AiMessages.t(locale, order.isDuplicate() ? "trace.createDup" : "trace.createOk",
                            order.getOrderNo(), quantity, product.getSkuCode(), money(order.getTotalAmount())),
                    "status=" + order.getOrderStatus() + ", node=" + order.getWarehouseNode()
                            + ", duplicate=" + order.isDuplicate(), dur);

            String body = AiMessages.t(locale, order.isDuplicate() ? "create.dupHead" : "create.okHead") + "\n"
                    + AiMessages.t(locale, "create.orderNo", order.getOrderNo()) + "\n"
                    + AiMessages.t(locale, "create.line", quantity, product.getSkuCode(), product.getProductName()) + "\n"
                    + AiMessages.t(locale, "create.total", money(order.getTotalAmount())) + "\n"
                    + AiMessages.t(locale, "create.status", order.getOrderStatus(), order.getWarehouseNode());
            return reply(locale, state, body, "CREATE_ORDER", order.getOrderNo(), order.isDuplicate());
        } catch (BizException ex) {
            long dur = System.currentTimeMillis() - started;
            recordTool(trace, TOOL_CREATE, SVC_PROCUREMENT, false,
                    AiMessages.t(locale, "trace.rejected", ex.getMessage()), "code=" + ex.getCode(), dur);
            return reply(locale, state, AiMessages.t(locale, "create.fail", ex.getMessage()),
                    "NONE", null, false);
        }
    }

    private AiChatResponse handleCancel(Long merchantId, String locale,
                                        List<AiToolCallVO> trace, AgentState state) {
        Ctx ctx = loadContext(merchantId, locale, trace);
        RestockOrderAggregateVO target = ctx.orders.stream()
                .filter(o -> STATUS_APPROVED.equals(o.getOrderStatus()))
                .max(Comparator.comparing(RestockOrderAggregateVO::getId))
                .orElse(null);
        if (target == null) {
            return reply(locale, state, AiMessages.t(locale, "cancel.none"), "NONE", null, false);
        }

        long started = System.currentTimeMillis();
        try {
            RestockOrderAggregateVO cancelled = procurementService.cancel(target.getId());
            long dur = System.currentTimeMillis() - started;

            state.mutated = true;
            state.action = "CANCEL_ORDER";
            state.orderNo = cancelled.getOrderNo();

            recordTool(trace, TOOL_CANCEL, SVC_PROCUREMENT, true,
                    AiMessages.t(locale, "trace.cancelled", cancelled.getOrderNo(),
                            money(cancelled.getTotalAmount())),
                    "status=" + cancelled.getOrderStatus() + ", node=" + cancelled.getWarehouseNode(), dur);

            String body = AiMessages.t(locale, "cancel.head") + "\n"
                    + AiMessages.t(locale, "cancel.orderNo", cancelled.getOrderNo()) + "\n"
                    + AiMessages.t(locale, "cancel.refund", money(cancelled.getTotalAmount())) + "\n"
                    + AiMessages.t(locale, "cancel.restored", cancelled.getWarehouseNode()) + "\n"
                    + AiMessages.t(locale, "cancel.status", cancelled.getOrderStatus());
            return reply(locale, state, body, "CANCEL_ORDER", cancelled.getOrderNo(), false);
        } catch (BizException ex) {
            long dur = System.currentTimeMillis() - started;
            recordTool(trace, TOOL_CANCEL, SVC_PROCUREMENT, false,
                    AiMessages.t(locale, "trace.rejected", ex.getMessage()), "code=" + ex.getCode(), dur);
            return reply(locale, state, AiMessages.t(locale, "cancel.fail", target.getOrderNo(), ex.getMessage()),
                    "NONE", null, false);
        }
    }

    private AiChatResponse handleSummary(Long merchantId, String locale,
                                         List<AiToolCallVO> trace, AgentState state) {
        Ctx ctx = loadContext(merchantId, locale, trace);
        if (ctx.orders.isEmpty()) {
            return reply(locale, state, AiMessages.t(locale, "summary.none"), "NONE", null, false);
        }
        Map<String, Long> byStatus = ctx.orders.stream()
                .collect(Collectors.groupingBy(RestockOrderAggregateVO::getOrderStatus,
                        LinkedHashMap::new, Collectors.counting()));
        String statusSummary = byStatus.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(", "));

        StringBuilder sb = new StringBuilder();
        sb.append(AiMessages.t(locale, "summary.header", ctx.orders.size(), statusSummary)).append("\n");
        ctx.orders.stream().limit(5).forEach(o -> sb.append(AiMessages.t(locale, "summary.line",
                        o.getOrderNo(), o.getQuantity(),
                        o.getProduct() == null ? "?" : o.getProduct().getSkuCode(),
                        money(o.getTotalAmount()), o.getOrderStatus())).append("\n"));
        recordTool(trace, TOOL_STORE_CATALOG, SVC_PROCUREMENT, true,
                AiMessages.t(locale, "trace.summarized", ctx.orders.size()), byStatus.toString(), 0L);
        return reply(locale, state, sb.toString().trim(), "NONE", null, false);
    }

    // ---------------------------------------------------------------------------------------------
    // Live context via OpenFeign
    // ---------------------------------------------------------------------------------------------

    /** Gather store profile, bulk catalog (+ promo) and recent orders, recording a trace per service. */
    private Ctx loadContext(Long merchantId, String locale, List<AiToolCallVO> trace) {
        Ctx ctx = new Ctx();

        long t0 = System.currentTimeMillis();
        MerchantDTO merchant = unwrap(merchantClient.getMerchant(merchantId));
        long d0 = System.currentTimeMillis() - t0;
        ctx.merchant = merchant;
        recordTool(trace, TOOL_STORE_CATALOG, SVC_MERCHANT, true,
                AiMessages.t(locale, "trace.store", merchant.getStoreName(), merchant.getTier(),
                        money(merchant.getCreditBalance())),
                "merchantId=" + merchant.getId() + ", status=" + merchant.getStatus(), d0);

        long t1 = System.currentTimeMillis();
        ctx.products = unwrap(warehouseClient.listProducts());
        long d1 = System.currentTimeMillis() - t1;
        BigDecimal promo = ctx.products.stream()
                .map(ProductDTO::getPromoRate)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(BigDecimal.ONE);
        ctx.promoRate = promo;
        recordTool(trace, TOOL_STORE_CATALOG, SVC_WAREHOUSE, true,
                AiMessages.t(locale, "trace.catalog", ctx.products.size(), promo),
                "skus=" + skuList(ctx.products), d1);

        long t2 = System.currentTimeMillis();
        ctx.orders = procurementService.listOrders().stream()
                .filter(o -> merchantId.equals(o.getMerchant() == null ? null : o.getMerchant().getId()))
                .collect(Collectors.toList());
        long d2 = System.currentTimeMillis() - t2;
        recordTool(trace, TOOL_STORE_CATALOG, SVC_PROCUREMENT, true,
                AiMessages.t(locale, "trace.orders", ctx.orders.size()),
                ctx.orders.stream().limit(3).map(RestockOrderAggregateVO::getOrderNo)
                        .collect(Collectors.joining(", ")), d2);

        return ctx;
    }

    // ---------------------------------------------------------------------------------------------
    // LLM-backed mode (OpenAI-compatible chat completions with tool calling)
    // ---------------------------------------------------------------------------------------------

    private AiChatResponse chatWithLlm(AiChatRequest request, String locale,
                                       List<AiToolCallVO> trace, AgentState state) throws Exception {
        Long merchantId = request.getMerchantId();
        ArrayNode messages = objectMapper.createArrayNode();
        messages.add(message("system", systemPrompt(locale)));
        messages.add(message("user", request.getMessage()));

        String reply = null;
        for (int step = 0; step < 5; step++) {
            ObjectNode payload = objectMapper.createObjectNode();
            payload.put("model", aiModel);
            payload.set("messages", messages);
            payload.set("tools", toolDefinitions());
            payload.put("tool_choice", "auto");

            JsonNode root = postChatCompletions(payload);
            JsonNode assistant = root.path("choices").path(0).path("message");
            JsonNode toolCalls = assistant.path("tool_calls");

            if (toolCalls.isArray() && toolCalls.size() > 0) {
                ObjectNode assistantMsg = message("assistant", assistant.path("content").asText(""));
                assistantMsg.set("tool_calls", toolCalls);
                messages.add(assistantMsg);

                for (JsonNode call : toolCalls) {
                    String name = call.path("function").path("name").asText();
                    String callId = call.path("id").asText("call");
                    JsonNode args = parseArgs(call.path("function").path("arguments").asText());
                    String result = executeToolCall(name, args, merchantId, locale, trace, state);
                    ObjectNode toolMsg = message("tool", result);
                    toolMsg.put("tool_call_id", callId);
                    messages.add(toolMsg);
                }
                continue;
            }

            reply = assistant.path("content").asText("");
            break;
        }

        if (reply == null || reply.isBlank()) {
            reply = AiMessages.t(locale, "llm.empty");
        }
        AiChatResponse response = new AiChatResponse();
        response.setReply(reply);
        response.setLocale(locale);
        response.setMutated(state.mutated);
        response.setAction(state.action);
        response.setOrderNo(state.orderNo);
        response.setDuplicate(state.duplicate);
        response.setSuggestions(defaultSuggestions(locale));
        return response;
    }

    private JsonNode postChatCompletions(ObjectNode payload) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(aiApiKey);
        String url = aiBaseUrl.replaceAll("/+$", "") + "/chat/completions";
        String body = restTemplate.postForObject(url, new HttpEntity<>(objectMapper.writeValueAsString(payload), headers),
                String.class);
        return objectMapper.readTree(body == null ? "{}" : body);
    }

    /** Execute one function call requested by the model and return a JSON result string. */
    private String executeToolCall(String name, JsonNode args, Long defaultMerchantId, String locale,
                                   List<AiToolCallVO> trace, AgentState state) {
        Long merchantId = args.path("merchantId").isMissingNode() || args.path("merchantId").isNull()
                ? defaultMerchantId : args.path("merchantId").asLong();
        try {
            ObjectNode result = objectMapper.createObjectNode();
            switch (name) {
                case TOOL_STORE_CATALOG -> {
                    Ctx ctx = loadContext(merchantId, locale, trace);
                    result.put("storeName", ctx.merchant.getStoreName());
                    result.put("tier", ctx.merchant.getTier());
                    result.put("creditBalance", String.valueOf(ctx.merchant.getCreditBalance()));
                    result.put("promoRate", String.valueOf(ctx.promoRate));
                    ArrayNode catalog = result.putArray("catalog");
                    for (ProductDTO p : ctx.products) {
                        ObjectNode node = catalog.addObject();
                        node.put("skuCode", p.getSkuCode());
                        node.put("productName", p.getProductName());
                        node.put("wholesalePrice", String.valueOf(p.getWholesalePrice()));
                        node.put("minOrderQty", p.getMinOrderQty());
                        node.put("availableStock", p.getAvailableStock());
                    }
                }
                case TOOL_QUOTE -> {
                    Long productId = resolveProductId(args, merchantId);
                    int qty = args.path("quantity").asInt(1);
                    Ctx ctx = loadContext(merchantId, locale, trace);
                    ProductDTO product = ctx.products.stream()
                            .filter(p -> p.getId().equals(productId)).findFirst().orElse(null);
                    if (product == null) {
                        result.put("error", "Unknown product");
                    } else {
                        Quote q = quote(ctx.merchant, product, qty);
                        result.put("skuCode", product.getSkuCode());
                        result.put("unitPrice", String.valueOf(q.unitPrice));
                        result.put("total", String.valueOf(q.total));
                    }
                    recordTool(trace, TOOL_QUOTE, SVC_PROCUREMENT, true,
                            AiMessages.t(locale, "trace.quoteComputed"), null, 0L);
                }
                case TOOL_CREATE -> {
                    Long productId = resolveProductId(args, merchantId);
                    int qty = args.path("quantity").asInt(1);
                    RestockRequestDTO req = new RestockRequestDTO();
                    req.setMerchantId(merchantId);
                    req.setProductId(productId);
                    req.setQuantity(qty);
                    RestockOrderAggregateVO order = procurementService.restock(req, null);
                    state.mutated = true;
                    state.action = "CREATE_ORDER";
                    state.orderNo = order.getOrderNo();
                    state.duplicate = order.isDuplicate();
                    result.put("orderNo", order.getOrderNo());
                    result.put("status", order.getOrderStatus());
                    result.put("duplicate", order.isDuplicate());
                    result.put("totalAmount", String.valueOf(order.getTotalAmount()));
                    recordTool(trace, TOOL_CREATE, SVC_PROCUREMENT, true,
                            AiMessages.t(locale, "trace.created", order.getOrderNo()), null, 0L);
                }
                case TOOL_CANCEL -> {
                    Long orderId = args.path("orderId").asLong(0);
                    RestockOrderAggregateVO target = orderId > 0
                            ? procurementService.listOrders().stream()
                                .filter(o -> o.getId().equals(orderId)).findFirst().orElse(null)
                            : procurementService.listOrders().stream()
                                .filter(o -> merchantId.equals(o.getMerchant() == null ? null : o.getMerchant().getId()))
                                .filter(o -> STATUS_APPROVED.equals(o.getOrderStatus()))
                                .max(Comparator.comparing(RestockOrderAggregateVO::getId)).orElse(null);
                    if (target == null) {
                        result.put("error", "No cancellable order found");
                    } else {
                        RestockOrderAggregateVO cancelled = procurementService.cancel(target.getId());
                        state.mutated = true;
                        state.action = "CANCEL_ORDER";
                        state.orderNo = cancelled.getOrderNo();
                        result.put("orderNo", cancelled.getOrderNo());
                        result.put("status", cancelled.getOrderStatus());
                        recordTool(trace, TOOL_CANCEL, SVC_PROCUREMENT, true,
                                AiMessages.t(locale, "trace.cancelledSimple", cancelled.getOrderNo()), null, 0L);
                    }
                }
                default -> result.put("error", "Unknown tool " + name);
            }
            return objectMapper.writeValueAsString(result);
        } catch (BizException ex) {
            recordTool(trace, name, SVC_PROCUREMENT, false,
                    AiMessages.t(locale, "trace.rejected", ex.getMessage()), "code=" + ex.getCode(), 0L);
            return "{\"error\":\"" + ex.getMessage() + "\"}";
        } catch (Exception ex) {
            recordTool(trace, name, SVC_PROCUREMENT, false,
                    AiMessages.t(locale, "trace.rejected", ex.getMessage()), null, 0L);
            return "{\"error\":\"tool execution failed\"}";
        }
    }

    private Long resolveProductId(JsonNode args, Long merchantId) {
        String sku = args.path("skuCode").asText(null);
        Long productId = args.path("productId").isMissingNode() ? null : args.path("productId").asLong(0);
        if (productId != null && productId > 0) {
            return productId;
        }
        return unwrap(warehouseClient.listProducts()).stream()
                .filter(p -> sku != null && sku.equalsIgnoreCase(p.getSkuCode()))
                .map(ProductDTO::getId)
                .findFirst()
                .orElseThrow(() -> new BizException(404, "Unknown SKU: " + sku));
    }

    private ArrayNode toolDefinitions() {
        ArrayNode tools = objectMapper.createArrayNode();

        ObjectNode catalogParams = objectMapper.createObjectNode();
        catalogParams.put("type", "object");
        catalogParams.putObject("properties").set("merchantId", property("integer", "Store / merchant id"));
        catalogParams.set("required", objectMapper.createArrayNode().add("merchantId"));
        tools.add(functionDef(TOOL_STORE_CATALOG,
                "Fetch the store profile (tier, credit), the bulk catalog with MOQ, available stock, "
                        + "the active bulk.discount.rate and the store's recent restock orders.",
                catalogParams));

        ObjectNode quoteParams = objectMapper.createObjectNode();
        quoteParams.put("type", "object");
        ObjectNode quoteProps = quoteParams.putObject("properties");
        quoteProps.set("merchantId", property("integer", "Store / merchant id"));
        quoteProps.set("skuCode", property("string", "Product SKU, e.g. SKU-1001"));
        quoteProps.set("quantity", property("integer", "Number of units"));
        quoteParams.set("required", objectMapper.createArrayNode().add("skuCode").add("quantity"));
        tools.add(functionDef(TOOL_QUOTE,
                "Calculate the priced quote (unit price and total) for a SKU and quantity using the "
                        + "merchant tier discount and the active promo rate.",
                quoteParams));

        ObjectNode createParams = objectMapper.createObjectNode();
        createParams.put("type", "object");
        ObjectNode createProps = createParams.putObject("properties");
        createProps.set("merchantId", property("integer", "Store / merchant id"));
        createProps.set("skuCode", property("string", "Product SKU"));
        createProps.set("quantity", property("integer", "Number of units"));
        createParams.set("required", objectMapper.createArrayNode().add("skuCode").add("quantity"));
        tools.add(functionDef(TOOL_CREATE,
                "Create a real restock order (deducts credit and warehouse stock). Idempotent and "
                        + "rolled back automatically if any downstream step fails.",
                createParams));

        ObjectNode cancelParams = objectMapper.createObjectNode();
        cancelParams.put("type", "object");
        ObjectNode cancelProps = cancelParams.putObject("properties");
        cancelProps.set("merchantId", property("integer", "Store / merchant id"));
        cancelProps.set("orderId", property("integer", "Order id (optional)"));
        cancelParams.set("required", objectMapper.createArrayNode().add("merchantId"));
        tools.add(functionDef(TOOL_CANCEL,
                "Cancel an APPROVED restock order, restoring stock and refunding credit. Omit orderId "
                        + "to cancel the merchant's latest APPROVED order.",
                cancelParams));

        return tools;
    }

    private ObjectNode functionDef(String name, String description, ObjectNode parameters) {
        ObjectNode fn = objectMapper.createObjectNode();
        fn.put("name", name);
        fn.put("description", description);
        fn.set("parameters", parameters);
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("type", "function");
        tool.set("function", fn);
        return tool;
    }

    private ObjectNode property(String type, String description) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("type", type);
        node.put("description", description);
        return node;
    }

    private ObjectNode message(String role, String content) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("role", role);
        node.put("content", content);
        return node;
    }

    private JsonNode parseArgs(String raw) {
        try {
            return StringUtils.hasText(raw) ? objectMapper.readTree(raw) : objectMapper.createObjectNode();
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    private String systemPrompt(String locale) {
        return "You are the AI Restock Advisor for a merchant wholesale & restock platform. "
                + "You help store owners decide what to restock, quote prices using their tier discount and the "
                + "active bulk.discount.rate promo, place real restock orders and cancel orders. "
                + "Always call the provided tools to read live data before answering; never invent prices or stock. "
                + "Prefer concise, friendly answers with bullet points. "
                + "Always reply in " + AiMessages.languageName(locale) + " (" + locale + "), "
                + "regardless of the language the user writes in.";
    }

    // ---------------------------------------------------------------------------------------------
    // Pricing / helpers
    // ---------------------------------------------------------------------------------------------

    private Quote quote(MerchantDTO merchant, ProductDTO product, int quantity) {
        BigDecimal unit = unitPrice(product, merchant);
        BigDecimal total = unit.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
        return new Quote(unit, total);
    }

    private BigDecimal unitPrice(ProductDTO product, MerchantDTO merchant) {
        BigDecimal promo = product.getPromoRate() == null ? BigDecimal.ONE : product.getPromoRate();
        return product.getWholesalePrice()
                .multiply(tierDiscount(merchant.getTier()))
                .multiply(promo)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** SILVER = 5% off (0.95), GOLD = 10% off (0.90), UNLIMITED PRO = 18% off (0.82) — mirrors the procurement pricing. */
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

    private AiChatResponse reply(String locale, AgentState state, String text, String action,
                                 String orderNo, boolean duplicate) {
        AiChatResponse response = new AiChatResponse();
        response.setReply(text);
        response.setLocale(locale);
        response.setAction(action);
        response.setOrderNo(orderNo);
        response.setDuplicate(duplicate);
        response.setMutated(state.mutated);
        response.setSuggestions(defaultSuggestions(locale));
        return response;
    }

    private List<String> defaultSuggestions(String locale) {
        return AiMessages.suggestions(locale);
    }

    private void recordTool(List<AiToolCallVO> trace, String tool, String service, boolean ok,
                            String summary, String detail, long durationMs) {
        AiToolCallVO call = new AiToolCallVO();
        call.setTool(tool);
        call.setService(service);
        call.setStatus(ok ? "OK" : "FAIL");
        call.setSummary(summary);
        call.setDetail(detail);
        call.setDurationMs(durationMs);
        call.setAt(LocalDateTime.now());
        trace.add(call);
    }

    private static ProductDTO findBySku(List<ProductDTO> products, String sku) {
        if (sku == null) {
            return null;
        }
        return products.stream().filter(p -> sku.equalsIgnoreCase(p.getSkuCode())).findFirst().orElse(null);
    }

    private static String skuList(List<ProductDTO> products) {
        return products.stream().map(ProductDTO::getSkuCode).collect(Collectors.joining(", "));
    }

    private static String extractSku(String message) {
        Matcher m = SKU_PATTERN.matcher(message);
        return m.find() ? "SKU-" + m.group(1) : null;
    }

    /** Extract the first bare integer that is not part of a SKU token. */
    private static Integer extractQuantity(String message) {
        String stripped = SKU_PATTERN.matcher(message).replaceAll(" ");
        Matcher m = INT_PATTERN.matcher(stripped);
        return m.find() ? Integer.parseInt(m.group(1)) : null;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static double ratio(Integer stock, Integer moq) {
        if (stock == null || moq == null || moq == 0) {
            return Double.MAX_VALUE;
        }
        return (double) stock / moq;
    }

    /** A product can be restocked only when it has an MOQ and enough stock to meet it. */
    private static boolean orderable(ProductDTO p) {
        return p.getMinOrderQty() != null && p.getMinOrderQty() > 0
                && p.getAvailableStock() != null && p.getAvailableStock() >= p.getMinOrderQty();
    }

    private static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String money(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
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

    // ---------------------------------------------------------------------------------------------
    // Small value holders
    // ---------------------------------------------------------------------------------------------

    /** Live context gathered from the three services. */
    private static class Ctx {
        MerchantDTO merchant;
        List<ProductDTO> products = List.of();
        List<RestockOrderAggregateVO> orders = List.of();
        BigDecimal promoRate = BigDecimal.ONE;
    }

    /** Mutable outcome of an agent turn. */
    private static class AgentState {
        boolean mutated;
        String action = "NONE";
        String orderNo;
        boolean duplicate;
    }

    private record Quote(BigDecimal unitPrice, BigDecimal total) {
    }
}
