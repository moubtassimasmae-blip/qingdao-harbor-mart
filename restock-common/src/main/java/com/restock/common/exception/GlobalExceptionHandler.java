package com.restock.common.exception;

import com.restock.common.result.Result;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Shared exception handler for every servlet-based business service.
 *
 * <p>It converts {@link BizException} and validation / unexpected failures into the unified
 * {@link Result} body together with the matching HTTP status, so callers never receive a bare
 * HTTP 500 / whitelabel error page.</p>
 *
 * <p>This advice is *not* auto-applied: the services that want it import it explicitly
 * (see the {@code @Import} on {@code MerchantApplication}, {@code WarehouseApplication} and
 * {@code ProcurementApplication}), which also keeps the reactive {@code api-gateway} free of
 * servlet-only exception types.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Business failures explicitly signalled by the domain layer. */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Void>> handleBizException(BizException ex) {
        return fail(ex.getCode(), ex.getMessage());
    }

    /** {@code @RequestBody} bean validation failures. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        return fail(HttpStatus.BAD_REQUEST.value(), firstFieldError(ex));
    }

    /** Query / form binding validation failures. */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<Result<Void>> handleBindException(BindException ex) {
        return fail(HttpStatus.BAD_REQUEST.value(), firstFieldError(ex));
    }

    /** Defensive guard for illegal arguments raised outside the domain layer. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Result<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        return fail(HttpStatus.BAD_REQUEST.value(), ex.getMessage());
    }

    /** Final safety net so that no unexpected error surfaces as a bare HTTP 500. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnexpected(Exception ex) {
        String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        return fail(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Unexpected error: " + message);
    }

    private static String firstFieldError(BindException ex) {
        return ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(GlobalExceptionHandler::describe)
                .orElse("Request validation failed");
    }

    private static String describe(FieldError error) {
        return error.getField() + " " + error.getDefaultMessage();
    }

    private static ResponseEntity<Result<Void>> fail(int code, String message) {
        HttpStatus status = HttpStatus.resolve(code);
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return ResponseEntity.status(status).body(Result.fail(code, message));
    }
}
