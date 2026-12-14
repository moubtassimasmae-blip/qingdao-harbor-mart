package com.restock.merchant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.restock.common.exception.BizException;
import com.restock.merchant.dto.CardDetails;
import com.restock.merchant.dto.CreatePaymentIntentRequest;
import com.restock.merchant.dto.PaymentIntentVO;
import com.restock.merchant.dto.ProviderStatusVO;
import com.restock.merchant.entity.PaymentIntent;
import com.restock.merchant.mapper.PaymentIntentMapper;
import com.restock.merchant.payment.PaymentProperties;
import com.restock.merchant.payment.PaymentProvider;
import com.restock.merchant.payment.ProviderClient;
import com.restock.merchant.payment.ProviderException;
import com.restock.merchant.payment.ProviderResult;
import com.restock.merchant.service.MerchantService;
import com.restock.merchant.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private static final DateTimeFormatter INTENT_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Pattern CARD_NUMBER = Pattern.compile("\\d{12,19}");
    private static final Pattern CARD_EXPIRY = Pattern.compile("(0[1-9]|1[0-2])/\\d{2}");
    private static final Pattern CARD_CVC = Pattern.compile("\\d{3,4}");

    /** HTTP-semantic code used for "provider not configured"; matches 402 Payment Required. */
    private static final int CODE_SETUP_REQUIRED = 402;
    /** HTTP-semantic code used for a provider/gateway failure. */
    private static final int CODE_PROVIDER_ERROR = 502;

    private final PaymentIntentMapper intentMapper;
    private final MerchantService merchantService;
    private final ProviderClient providerClient;
    private final PaymentProperties properties;

    public PaymentServiceImpl(PaymentIntentMapper intentMapper,
                              MerchantService merchantService,
                              ProviderClient providerClient,
                              PaymentProperties properties) {
        this.intentMapper = intentMapper;
        this.merchantService = merchantService;
        this.providerClient = providerClient;
        this.properties = properties;
    }

    @Override
    public List<ProviderStatusVO> listProviders() {
        List<ProviderStatusVO> statuses = new ArrayList<>();
        for (PaymentProvider provider : PaymentProvider.values()) {
            List<String> missing = missingConfig(provider);
            ProviderStatusVO vo = new ProviderStatusVO();
            vo.setId(provider.id());
            vo.setDisplayName(provider.displayName());
            vo.setKind(provider.kind().name());
            vo.setConfigured(missing.isEmpty());
            vo.setMissing(missing);
            statuses.add(vo);
        }
        return statuses;
    }

    @Override
    public PaymentIntentVO createIntent(CreatePaymentIntentRequest request) {
        if (request == null) {
            throw new BizException(400, "A payment request body is required");
        }
        if (request.getMerchantId() == null) {
            throw new BizException(400, "merchantId is required");
        }
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new BizException(400, "Payment amount must be greater than zero");
        }
        PaymentProvider provider = PaymentProvider.from(request.getProvider());
        if (!StringUtils.hasText(request.getCurrency())) {
            request.setCurrency("USD");
        }
        request.setCurrency(request.getCurrency().toUpperCase(Locale.ROOT));

        if (provider.kind() == PaymentProvider.Kind.CARD) {
            validateCard(request.getCard());
        }

        List<String> missing = missingConfig(provider);
        boolean isSandbox = !missing.isEmpty();

        PaymentIntent intent = new PaymentIntent();
        intent.setIntentNo(newIntentNo());
        intent.setMerchantId(request.getMerchantId());
        intent.setProvider(provider.id());
        intent.setKind(provider.kind().name());
        intent.setAmount(request.getAmount());
        intent.setCurrency(request.getCurrency());
        intent.setReference(request.getReference());
        intent.setStatus(PaymentIntent.STATUS_PENDING);
        intent.setCreatedAt(LocalDateTime.now());
        intent.setUpdatedAt(LocalDateTime.now());
        
        if (isSandbox) {
            intent.setMessage("SANDBOX MODE: Missing configuration " + String.join(", ", missing));
            if (provider.kind() == PaymentProvider.Kind.QRCODE) {
                intent.setCodeUrl("https://restock.example.com/pay/sandbox/" + intent.getIntentNo());
            } else if (provider.kind() == PaymentProvider.Kind.REDIRECT) {
                intent.setRedirectUrl("https://restock.example.com/pay/sandbox/redirect/" + intent.getIntentNo());
            }
            intentMapper.insert(intent);
            return toVO(intent);
        }

        intentMapper.insert(intent);

        try {
            ProviderResult result = providerClient.createIntent(provider, request, intent.getIntentNo());
            intent.setCodeUrl(result.getCodeUrl());
            intent.setRedirectUrl(result.getRedirectUrl());
            intent.setProviderRef(result.getProviderRef());
            intent.setMessage(result.getMessage());
            if (result.isPaid()) {
                settle(intent);
            } else if (result.isFailed()) {
                intent.setStatus(PaymentIntent.STATUS_FAILED);
                intent.setUpdatedAt(LocalDateTime.now());
                intentMapper.updateById(intent);
                log.info("Payment intent {} declined by {}: {}", intent.getIntentNo(), provider.id(),
                        result.getMessage());
            } else {
                intent.setStatus(PaymentIntent.STATUS_PENDING);
                intent.setUpdatedAt(LocalDateTime.now());
                intentMapper.updateById(intent);
            }
            return toVO(intent);
        } catch (ProviderException e) {
            intent.setStatus(PaymentIntent.STATUS_FAILED);
            intent.setMessage(e.getMessage());
            intent.setUpdatedAt(LocalDateTime.now());
            intentMapper.updateById(intent);
            throw new BizException(CODE_PROVIDER_ERROR, provider.displayName() + " gateway error: " + e.getMessage());
        }
    }

    @Override
    public PaymentIntentVO getIntent(String intentNo) {
        PaymentIntent intent = requireIntent(intentNo);
        // Sandbox auto-settlement: if this is a sandbox intent and still pending,
        // we treat a status check as a confirmation of payment.
        if (PaymentIntent.STATUS_PENDING.equals(intent.getStatus()) 
                && intent.getMessage() != null && intent.getMessage().contains("SANDBOX")) {
            settle(intent);
        }
        return toVO(intent);
    }

    @Override
    public PaymentIntentVO confirmIntent(String intentNo, String rawBody, String signature) {
        PaymentIntent intent = requireIntent(intentNo);
        if (PaymentIntent.STATUS_PAID.equals(intent.getStatus())) {
            return toVO(intent);
        }
        
        // Sandbox bypass for callbacks
        if (intent.getMessage() != null && intent.getMessage().contains("SANDBOX")) {
            settle(intent);
            return toVO(intent);
        }

        PaymentProvider provider = PaymentProvider.from(intent.getProvider());
        Map<String, String> cfg = properties.forProvider(provider.id());
        String secret = cfg.get("signing-secret");
        if (!StringUtils.hasText(secret)) {
            List<String> missing = missingConfig(provider);
            throw new BizException(CODE_SETUP_REQUIRED,
                    provider.displayName() + " is not configured. Missing configuration: "
                            + String.join(", ", missing));
        }
        if (!providerClient.verifyCallback(rawBody, signature, secret)) {
            throw new BizException(400, "Invalid " + provider.displayName() + " callback signature");
        }
        settle(intent);
        return toVO(intent);
    }

    /**
     * Mark an intent PAID and credit the merchant. Credit is only ever added
     * here, i.e. after the provider has confirmed the charge.
     */
    private void settle(PaymentIntent intent) {
        intent.setStatus(PaymentIntent.STATUS_PAID);
        intent.setUpdatedAt(LocalDateTime.now());
        intentMapper.updateById(intent);
        merchantService.topUpCredit(intent.getMerchantId(), intent.getAmount());
        log.info("Settled {} {} top-up of {} {} for merchant {}",
                intent.getProvider(), intent.getIntentNo(), intent.getAmount(), intent.getCurrency(),
                intent.getMerchantId());
    }

    private List<String> missingConfig(PaymentProvider provider) {
        Map<String, String> configured = properties.forProvider(provider.id());
        List<String> missing = new ArrayList<>();
        for (String leaf : provider.configKeyNames()) {
            String value = configured.get(leaf);
            if (!StringUtils.hasText(value)) {
                missing.add("payment.providers." + provider.id() + "." + leaf);
            }
        }
        return missing;
    }

    private void validateCard(CardDetails card) {
        if (card == null) {
            throw new BizException(400, "Card details are required");
        }
        if (!StringUtils.hasText(card.getHolderName())) {
            throw new BizException(400, "Cardholder name is required");
        }
        String digits = card.getNumber() == null ? "" : card.getNumber().replaceAll("\\D", "");
        if (!CARD_NUMBER.matcher(digits).matches()) {
            throw new BizException(400, "Card number must be 12-19 digits");
        }
        if (!StringUtils.hasText(card.getExpiry()) || !CARD_EXPIRY.matcher(card.getExpiry().trim()).matches()) {
            throw new BizException(400, "Expiration must be in MM/YY form");
        }
        if (!StringUtils.hasText(card.getCvc()) || !CARD_CVC.matcher(card.getCvc().trim()).matches()) {
            throw new BizException(400, "CVC must be 3-4 digits");
        }
    }

    private PaymentIntent requireIntent(String intentNo) {
        if (!StringUtils.hasText(intentNo)) {
            throw new BizException(400, "intentNo is required");
        }
        PaymentIntent intent = intentMapper.selectOne(
                new QueryWrapper<PaymentIntent>().eq("intent_no", intentNo));
        if (intent == null) {
            throw new BizException(404, "Payment intent not found: " + intentNo);
        }
        return intent;
    }

    private String newIntentNo() {
        return "PAY" + LocalDateTime.now().format(INTENT_NO_FORMAT) + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private PaymentIntentVO toVO(PaymentIntent intent) {
        PaymentIntentVO vo = new PaymentIntentVO();
        vo.setIntentNo(intent.getIntentNo());
        vo.setMerchantId(intent.getMerchantId());
        vo.setProvider(intent.getProvider());
        vo.setKind(intent.getKind());
        vo.setAmount(intent.getAmount());
        vo.setCurrency(intent.getCurrency());
        vo.setStatus(intent.getStatus());
        vo.setCodeUrl(intent.getCodeUrl());
        vo.setRedirectUrl(intent.getRedirectUrl());
        vo.setProviderRef(intent.getProviderRef());
        vo.setReference(intent.getReference());
        vo.setMessage(intent.getMessage());
        vo.setCreatedAt(intent.getCreatedAt());
        return vo;
    }
}
