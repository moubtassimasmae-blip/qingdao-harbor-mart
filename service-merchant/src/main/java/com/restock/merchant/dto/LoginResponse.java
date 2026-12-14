package com.restock.merchant.dto;

import com.restock.common.dto.MerchantDTO;
import lombok.Data;

import java.io.Serializable;

/**
 * Login result: the signed JWT the SPA stores as its bearer token plus the
 * authenticated merchant profile used to render the dashboard KPIs.
 */
@Data
public class LoginResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String token;
    private String tokenType = "Bearer";
    private MerchantDTO merchant;
}
