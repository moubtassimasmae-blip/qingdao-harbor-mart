package com.restock.procurement.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restock.common.exception.BizException;
import com.restock.common.result.Result;
import feign.Response;
import feign.Util;
import feign.codec.ErrorDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Translates non-2xx OpenFeign responses back into {@link BizException}.
 *
 * <p>The merchant / warehouse services expose business failures as a {@link Result} body together
 * with a matching HTTP status. Without this decoder Feign would raise a raw
 * {@code FeignException} (which Sentinel would treat as a downstream outage). Decoding the
 * structured body instead keeps business errors meaningful and - because {@link BizException}
 * is ignored by the Sentinel fallback - prevents validation errors from being masked as
 * degradations. Genuine connectivity failures still carry no body and keep flowing to the
 * Sentinel fallback.</p>
 */
@Configuration
public class FeignErrorDecoderConfig {

    private static final Logger log = LoggerFactory.getLogger(FeignErrorDecoderConfig.class);

    @Bean
    public ErrorDecoder restockFeignErrorDecoder(ObjectMapper objectMapper) {
        return (methodKey, response) -> {
            int status = response.status();
            String body = readBody(response);
            if (body != null && !body.isBlank()) {
                try {
                    Result<?> result = objectMapper.readValue(body, Result.class);
                    if (result.getMsg() != null) {
                        return new BizException(result.getCode() != 0 ? result.getCode() : status, result.getMsg());
                    }
                } catch (IOException ignored) {
                    // Body was not a Result payload - fall through to the generic message below.
                }
            }
            log.warn("Downstream call '{}' failed with HTTP status {}", methodKey, status);
            return new BizException(status, "Downstream service call failed with status " + status);
        };
    }

    private static String readBody(Response response) {
        if (response.body() == null) {
            return null;
        }
        try {
            return Util.toString(response.body().asReader(StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null;
        }
    }
}
