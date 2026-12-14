package com.restock.merchant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.restock.common.dto.MerchantDTO;
import com.restock.common.exception.BizException;
import com.restock.common.util.JwtUtil;
import com.restock.merchant.dto.LoginResponse;
import com.restock.merchant.entity.Merchant;
import com.restock.merchant.mapper.MerchantMapper;
import com.restock.merchant.service.MerchantService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Service
public class MerchantServiceImpl implements MerchantService {

    private static final Integer STATUS_ACTIVE = 1;

    /** Membership tiers the platform recognises (in ascending perk order). */
    private static final Set<String> ALLOWED_TIERS = Set.of("SILVER", "GOLD", "UNLIMITED PRO");

    private final MerchantMapper merchantMapper;

    public MerchantServiceImpl(MerchantMapper merchantMapper) {
        this.merchantMapper = merchantMapper;
    }

    @Override
    public LoginResponse login(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BizException(400, "Username and password are required");
        }
        Merchant merchant = merchantMapper.selectOne(
                new QueryWrapper<Merchant>().eq("username", username));
        if (merchant == null || !password.equals(merchant.getPassword())) {
            throw new BizException(401, "Invalid username or password");
        }
        if (!STATUS_ACTIVE.equals(merchant.getStatus())) {
            throw new BizException(403, "Merchant account is not active");
        }
        MerchantDTO dto = toDTO(merchant);
        LoginResponse response = new LoginResponse();
        response.setMerchant(dto);
        response.setToken(issueToken(merchant));
        return response;
    }

    /** Issue a signed JWT (HS256) consumed by the api-gateway's global auth filter. */
    private String issueToken(Merchant merchant) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("merchantId", merchant.getId());
        claims.put("username", merchant.getUsername());
        claims.put("storeName", merchant.getStoreName());
        claims.put("tier", merchant.getTier());
        return JwtUtil.generateToken(merchant.getUsername(), claims);
    }

    @Override
    public MerchantDTO getById(Long id) {
        return toDTO(requireMerchant(id));
    }

    @Override
    public MerchantDTO deductCredit(Long id, BigDecimal amount) {
        if (amount == null || amount.signum() < 0) {
            throw new BizException(400, "Deduction amount must not be negative");
        }
        Merchant merchant = requireMerchant(id);
        if (merchant.getCreditBalance().compareTo(amount) < 0) {
            throw new BizException(400, "Insufficient credit balance");
        }
        merchant.setCreditBalance(merchant.getCreditBalance().subtract(amount));
        merchantMapper.updateById(merchant);
        return toDTO(merchant);
    }

    @Override
    public MerchantDTO refundCredit(Long id, BigDecimal amount) {
        if (amount == null || amount.signum() < 0) {
            throw new BizException(400, "Refund amount must not be negative");
        }
        Merchant merchant = requireMerchant(id);
        merchant.setCreditBalance(merchant.getCreditBalance().add(amount));
        merchantMapper.updateById(merchant);
        return toDTO(merchant);
    }

    @Override
    public MerchantDTO topUpCredit(Long id, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BizException(400, "Top-up amount must be positive");
        }
        Merchant merchant = requireMerchant(id);
        merchant.setCreditBalance(merchant.getCreditBalance().add(amount));
        merchantMapper.updateById(merchant);
        return toDTO(merchant);
    }

    @Override
    public MerchantDTO updateTier(Long id, String tier) {
        if (!StringUtils.hasText(tier)) {
            throw new BizException(400, "Tier is required");
        }
        String normalized = tier.trim().toUpperCase();
        if (!ALLOWED_TIERS.contains(normalized)) {
            throw new BizException(400, "Unknown membership tier: " + tier);
        }
        Merchant merchant = requireMerchant(id);
        merchant.setTier(normalized);
        merchantMapper.updateById(merchant);
        return toDTO(merchant);
    }

    private Merchant requireMerchant(Long id) {
        if (id == null) {
            throw new BizException(400, "Merchant id is required");
        }
        Merchant merchant = merchantMapper.selectById(id);
        if (merchant == null) {
            throw new BizException(404, "Merchant not found: " + id);
        }
        return merchant;
    }

    private MerchantDTO toDTO(Merchant merchant) {
        MerchantDTO dto = new MerchantDTO();
        dto.setId(merchant.getId());
        dto.setUsername(merchant.getUsername());
        dto.setStoreName(merchant.getStoreName());
        dto.setTier(merchant.getTier());
        dto.setCreditBalance(merchant.getCreditBalance());
        dto.setStatus(merchant.getStatus());
        return dto;
    }
}
