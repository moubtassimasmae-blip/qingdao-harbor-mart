package com.restock.merchant.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restock.merchant.dto.CardDetails;
import com.restock.merchant.dto.CreatePaymentIntentRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generic HTTP provider adapter.
 *
 * <p>It POSTs a JSON intent to the provider {@code endpoint} configured under
 * {@code payment.providers.<id>}, signed with an {@code X-Pay-Signature}
 * (base64 HMAC-SHA256) header when a {@code signing-secret} is present, and maps
 * the provider's JSON reply ({@code code_url} / {@code redirect_url} / {@code id}
 * / {@code status}) onto a {@link ProviderResult}.</p>
 *
 * <p>The same signing scheme is used to verify asynchronous callbacks, so a
 * confirmed top-up can only ever be credited from a genuinely provider-signed
 * payload. If the provider is mis-configured or returns an error, the failure is
 * raised as a {@link ProviderException} and surfaced verbatim - a payment is
 * never faked.</p>
 */
@Component
public class HttpProviderClient implements ProviderClient {

    private static final String SIGNATURE_HEADER = "X-Pay-Signature";

    private final PaymentProperties properties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public HttpProviderClient(PaymentProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getTimeoutMs());
        factory.setReadTimeout(properties.getTimeoutMs());
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public ProviderResult createIntent(PaymentProvider provider, CreatePaymentIntentRequest request, String intentNo) {
        Map<String, String> cfg = properties.forProvider(provider.id());
        String endpoint = cfg.get("endpoint");
        if (!StringUtils.hasText(endpoint)) {
            // Defensive: the service already blocks unconfigured providers.
            throw new ProviderException(provider.displayName() + " has no configured endpoint");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("intentNo", intentNo);
        body.put("provider", provider.id());
        body.put("kind", provider.kind().name());
        body.put("amount", request.getAmount());
        body.put("currency", request.getCurrency());
        body.put("reference", request.getReference());
        // Forward every non-secret provider setting (merchant ids, app ids, ...) so the
        // provider can identify the account. The signing secret itself is never sent.
        cfg.forEach((key, value) -> {
            if (!"endpoint".equals(key) && !"signing-secret".equals(key)) {
                body.put(key, value);
            }
        });
        CardDetails card = request.getCard();
        if (card != null) {
            Map<String, Object> cardBody = new LinkedHashMap<>();
            cardBody.put("holderName", card.getHolderName());
            cardBody.put("number", card.getNumber());
            cardBody.put("expiry", card.getExpiry());
            cardBody.put("cvc", card.getCvc());
            body.put("card", cardBody);
        }

        String json;
        try {
            json = objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new ProviderException("Could not serialise the provider request: " + e.getMessage(), e);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String secret = cfg.get("signing-secret");
        if (StringUtils.hasText(secret)) {
            headers.set(SIGNATURE_HEADER, sign(json, secret));
        }

        ResponseEntity<Map> response;
        try {
            response = restTemplate.postForEntity(endpoint, new HttpEntity<>(json, headers), Map.class);
        } catch (RestClientException e) {
            throw new ProviderException(provider.displayName() + " gateway error: " + e.getMessage(), e);
        }

        Map<?, ?> reply = response.getBody();
        if (!response.getStatusCode().is2xxSuccessful() || reply == null) {
            throw new ProviderException(provider.displayName() + " returned HTTP " + response.getStatusCode().value());
        }

        ProviderResult result = new ProviderResult();
        result.setCodeUrl(text(reply.get("code_url")));
        result.setRedirectUrl(text(reply.get("redirect_url")));
        result.setProviderRef(firstText(reply.get("id"), reply.get("provider_ref"), reply.get("trade_no")));
        result.setMessage(text(reply.get("message")));
        String status = text(reply.get("status"));
        result.setPaid("PAID".equalsIgnoreCase(status) || "SUCCESS".equalsIgnoreCase(status)
                || "SUCCEEDED".equalsIgnoreCase(status));
        result.setFailed("FAILED".equalsIgnoreCase(status) || "DECLINED".equalsIgnoreCase(status));

        if (provider.kind() == PaymentProvider.Kind.QRCODE && !StringUtils.hasText(result.getCodeUrl())) {
            throw new ProviderException(provider.displayName() + " did not return a code_url for QR checkout");
        }
        if (provider.kind() == PaymentProvider.Kind.REDIRECT && !StringUtils.hasText(result.getRedirectUrl())) {
            throw new ProviderException(provider.displayName() + " did not return a redirect_url for hosted checkout");
        }
        return result;
    }

    @Override
    public boolean verifyCallback(String rawBody, String signature, String secret) {
        if (!StringUtils.hasText(signature) || !StringUtils.hasText(secret) || rawBody == null) {
            return false;
        }
        String expected = sign(rawBody, secret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.trim().getBytes(StandardCharsets.UTF_8));
    }

    /** Base64(HMAC-SHA256(payload, secret)). */
    static String sign(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new ProviderException("Could not sign the provider payload: " + e.getMessage(), e);
        }
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String firstText(Object... values) {
        for (Object v : values) {
            if (v != null && StringUtils.hasText(String.valueOf(v))) {
                return String.valueOf(v);
            }
        }
        return null;
    }
}
