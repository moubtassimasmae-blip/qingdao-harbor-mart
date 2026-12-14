package com.restock.merchant.dto;

import lombok.Data;

/**
 * Card details collected for a card (Visa) payment. Only ever forwarded to the
 * configured provider over TLS and never persisted or logged server-side.
 */
@Data
public class CardDetails {

    /** Name embossed on the card. */
    private String holderName;

    /** Primary account number (digits / spaces only). */
    private String number;

    /** Expiry in {@code MM/YY} form. */
    private String expiry;

    /** Card security code. */
    private String cvc;
}
