package com.github.axinger.auth.service.jwt;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import cn.hutool.jwt.JWTValidator;
import cn.hutool.jwt.signers.JWTSignerUtil;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 服务间认证工具类
 *
 * <p>使用 Hutool JWT 实现，基于 HMAC-SHA256 签名。</p>
 *
 * <p>Token 结构：</p>
 * <pre>
 * Header: { "alg": "HS256", "typ": "JWT" }
 * Payload: {
 *     "iss": "order-service",      // 签发者（调用方）
 *     "aud": "user-service",       // 接收方（被调方）
 *     "sub": "order-service",      // 主体（服务标识）
 *     "iat": 1700000000,           // 签发时间
 *     "exp": 1700000300,           // 过期时间
 *     "jti": "uuid",               // 唯一标识（防重放）
 *     "svc": "order-service"       // 自定义：服务名
 * }
 * Signature: HMAC-SHA256(base64(header) + "." + base64(payload), secret)
 * </pre>
 */
public class JwtServiceAuthUtil {

    private final JwtServiceAuthProperties properties;

    public JwtServiceAuthUtil(JwtServiceAuthProperties properties) {
        this.properties = properties;
    }

    /**
     * 生成服务间调用 JWT Token
     *
     * @param serviceId 调用方服务唯一标识
     * @return JWT Token 字符串
     */
    public String generateToken(String serviceId) {
        return generateToken(serviceId, new HashMap<>());
    }

    /**
     * 生成服务间调用 JWT Token（携带自定义扩展信息）
     *
     * @param serviceId 调用方服务唯一标识
     * @param extraClaims 额外声明（如调用方 IP、权限范围等）
     * @return JWT Token 字符串
     */
    public String generateToken(String serviceId, Map<String, Object> extraClaims) {
        Date now = new Date();
        Date expireAt = DateUtil.offsetSecond(now, (int) properties.getExpireSeconds());

        JWT jwt = JWT.create()
                // Header
                .setSigner(JWTSignerUtil.hs256(properties.getSecret().getBytes()))
                // Payload - Registered Claims
                .setIssuer(properties.getIssuer())
                .setAudience(properties.getAudience())
                .setSubject(serviceId)
                .setIssuedAt(now)
                .setNotBefore(now)
                .setExpiresAt(expireAt)
                // Payload - Private Claims
                .setPayload("svc", serviceId)
                .setPayload("jti", cn.hutool.core.util.IdUtil.fastSimpleUUID());

        // 添加自定义声明
        if (extraClaims != null) {
            extraClaims.forEach(jwt::setPayload);
        }

        return jwt.sign();
    }

    /**
     * 解析并验证 JWT Token
     *
     * @param token JWT Token 字符串
     * @return 解析后的 JWT 对象
     * @throws cn.hutool.jwt.JWTException 验证失败时抛出
     */
    public JWT parseAndVerify(String token) {
        if (StrUtil.isBlank(token)) {
            throw new IllegalArgumentException("Token 不能为空");
        }

        // 1. 基础验证（签名 + 过期时间）
        JWT jwt = JWTUtil.parseToken(token);
        jwt.setKey(properties.getSecret().getBytes());

        if (!jwt.verify()) {
            throw new cn.hutool.jwt.JWTException("Token 签名验证失败");
        }

        // 2. 验证签发者（必须是信任的服务）
        String issuer = (String) jwt.getPayload("iss");
        if (StrUtil.isNotBlank(properties.getIssuer()) && !properties.getIssuer().equals(issuer)) {
            throw new cn.hutool.jwt.JWTException("Token issuer 不匹配，期望: " + properties.getIssuer());
        }

        // 3. 验证 audience（必须是本服务）
        // Hutool 将 aud 解析为 JSONArray（JWT 规范中 aud 可以是数组）
        Object audObj = jwt.getPayload("aud");
        String audience;
        if (audObj instanceof cn.hutool.json.JSONArray) {
            audience = ((cn.hutool.json.JSONArray) audObj).getStr(0);
        } else {
            audience = audObj != null ? audObj.toString() : null;
        }
        if (StrUtil.isNotBlank(properties.getAudience())
                && !properties.getAudience().equals(audience)) {
            throw new cn.hutool.jwt.JWTException("Token audience 不匹配，期望: " + properties.getAudience());
        }

        // 4. 验证有效期（exp 字段在 verify() 时已由 Hutool 校验，这里额外用 Validator 确保）
        try {
            JWTValidator.of(token).validateDate(DateUtil.date(), 0);
        } catch (Exception e) {
            throw new cn.hutool.jwt.JWTException("Token 已过期: " + e.getMessage());
        }

        return jwt;
    }

    /**
     * 从 JWT 中获取调用方服务标识
     */
    public String getServiceId(JWT jwt) {
        Object svc = jwt.getPayload("svc");
        return svc != null ? svc.toString() : (String) jwt.getPayload("sub");
    }
}
