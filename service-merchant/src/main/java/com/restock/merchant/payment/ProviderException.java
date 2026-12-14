package com.restock.merchant.payment;

/**
 * Raised when a configured provider rejects a request, is unreachable, or
 * returns a malformed response. The message is surfaced verbatim to the caller
 * so the real provider error is never masked.
 */
public class ProviderException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ProviderException(String message) {
        super(message);
    }

    public ProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
