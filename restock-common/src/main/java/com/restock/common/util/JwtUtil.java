package com.restock.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Framework-agnostic JWT helper (no servlet dependency, usable by both
 * servlet services and the reactive gateway).
 */
public final class JwtUtil {

    /** HS256 requires a key of at least 256 bits. */
    private static final String DEFAULT_SECRET =
            "restock-cloud-jwt-secret-key-please-change-in-production-256bit";

    private static final Key SIGNING_KEY =
            Keys.hmacShaKeyFor(DEFAULT_SECRET.getBytes(StandardCharsets.UTF_8));

    /** Default token time-to-live: 24 hours. */
    private static final long DEFAULT_TTL_MILLIS = 24 * 60 * 60 * 1000L;

    private JwtUtil() {
    }

    public static String generateToken(String subject, Map<String, Object> claims) {
        return generateToken(subject, claims, DEFAULT_TTL_MILLIS);
    }

    public static String generateToken(String subject, Map<String, Object> claims, long ttlMillis) {
        Date now = new Date();
        return Jwts.builder()
                .setClaims(claims == null ? new HashMap<>() : claims)
                .setSubject(subject)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + ttlMillis))
                .signWith(SIGNING_KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    public static Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(SIGNING_KEY)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public static String getSubject(String token) {
        return parseToken(token).getSubject();
    }

    public static boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
