package com.restock.merchant.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * Login request body for {@code POST /merchant/login}.
 */
@Data
public class LoginRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String username;
    private String password;
}
