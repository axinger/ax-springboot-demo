package com.github.axinger.auth.service.jwt;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import cn.hutool.jwt.JWTValidator;
import cn.hutool.jwt.signers.JWTSignerUtil;
import cn.hutool.json.JSONObject;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 参数签名工具 — 将请求参数放入 JWT Payload，实现参数防篡改
 *
 * <p>与 {@link JwtServiceAuthUtil} 的区别：</p>
 * <ul>
 *   <li>{@code JwtServiceAuthUtil}：JWT 只携带身份信息，业务参数在 Body/Query 中传递</li>
 *   <li>{@code JwtParamAuthUtil}：<b>业务参数放入 JWT Payload</b>，签名覆盖参数本身</li>
 * </ul>
 *
 * <p><b>使用流程：</b></p>
 * <pre>
 * A 服务（调用方）：
 *   1. 将业务参数放入 Map
 *   2. jwtParamUtil.generateToken("order-service", params)
 *      → JWT Payload: { iss, aud, exp, svc, params: { userId: 1, amount: 99 } }
 *   3. 将 JWT 放入 Header，发送请求（URL/Body 不再传业务参数）
 *
 * B 服务（被调方）：
 *   1. 从 Header 提取 JWT
 *   2. jwtParamUtil.parseAndVerify(token)
 *      → 验证签名（参数篡改则失败）
 *      → 验证有效期
 *   3. 从 JWT Payload 取出 params → 执行业务
 * </pre>
 *
 * <p><b>效果：</b>等价于 Sa-Token Sign 的"签名覆盖参数"，但用 JWT 标准格式实现。</p>
 */
public class JwtParamAuthUtil {

    private final JwtServiceAuthProperties properties;

    public JwtParamAuthUtil(JwtServiceAuthProperties properties) {
        this.properties = properties;
    }

    /**
     * 生成携带业务参数的 JWT Token
     *
     * @param serviceId 调用方服务标识
     * @param params    业务参数（会被签名保护）
     * @return JWT Token
     */
    public String generateToken(String serviceId, Map<String, Object> params) {
        return generateToken(serviceId, params, new HashMap<>());
    }

    /**
     * 生成携带业务参数的 JWT Token（含额外元数据）
     *
     * @param serviceId   调用方服务标识
     * @param params      业务参数
     * @param extraClaims 额外声明（如 clientIp、serviceName 等，不会放入 params）
     * @return JWT Token
     */
    public String generateToken(String serviceId, Map<String, Object> params,
                                Map<String, Object> extraClaims) {
        Date now = new Date();
        Date expireAt = DateUtil.offsetSecond(now, (int) properties.getExpireSeconds());

        JWT jwt = JWT.create()
                .setSigner(JWTSignerUtil.hs256(properties.getSecret().getBytes()))
                // 注册声明
                .setIssuer(properties.getIssuer())
                .setAudience(properties.getAudience())
                .setSubject(serviceId)
                .setIssuedAt(now)
                .setNotBefore(now)
                .setExpiresAt(expireAt)
                // 私有声明
                .setPayload("svc", serviceId)
                .setPayload("jti", IdUtil.fastSimpleUUID());

        // 额外元数据（服务名、IP 等）
        if (extraClaims != null) {
            extraClaims.forEach(jwt::setPayload);
        }

        // 【核心】业务参数放入 "params" 字段，签名会覆盖它
        if (params != null && !params.isEmpty()) {
            jwt.setPayload("params", params);
        }

        return jwt.sign();
    }

    /**
     * 解析并验证 JWT Token
     *
     * @return 验证通过的 JWT 对象
     */
    public JWT parseAndVerify(String token) {
        if (StrUtil.isBlank(token)) {
            throw new IllegalArgumentException("Token 不能为空");
        }

        JWT jwt = JWTUtil.parseToken(token);
        jwt.setKey(properties.getSecret().getBytes());

        // 1. 签名验证
        if (!jwt.verify()) {
            throw new cn.hutool.jwt.JWTException("Token 签名验证失败（参数可能被篡改）");
        }

        // 2. 签发者验证
        String issuer = (String) jwt.getPayload("iss");
        if (StrUtil.isNotBlank(properties.getIssuer()) && !properties.getIssuer().equals(issuer)) {
            throw new cn.hutool.jwt.JWTException("Token issuer 不匹配");
        }

        // 3. audience 验证
        Object audObj = jwt.getPayload("aud");
        String audience;
        if (audObj instanceof cn.hutool.json.JSONArray) {
            audience = ((cn.hutool.json.JSONArray) audObj).getStr(0);
        } else {
            audience = audObj != null ? audObj.toString() : null;
        }
        if (StrUtil.isNotBlank(properties.getAudience())
                && !properties.getAudience().equals(audience)) {
            throw new cn.hutool.jwt.JWTException("Token audience 不匹配");
        }

        // 4. 有效期验证
        try {
            JWTValidator.of(token).validateDate(DateUtil.date(), 0);
        } catch (Exception e) {
            throw new cn.hutool.jwt.JWTException("Token 已过期");
        }

        return jwt;
    }

    /**
     * 从 JWT 中提取业务参数
     *
     * @return 业务参数 Map（不会被 null）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getParams(JWT jwt) {
        Object paramsObj = jwt.getPayload("params");
        if (paramsObj instanceof JSONObject) {
            return ((JSONObject) paramsObj).toBean(Map.class);
        }
        if (paramsObj instanceof Map) {
            return (Map<String, Object>) paramsObj;
        }
        return new HashMap<>();
    }

    /**
     * 从 JWT 中提取单个参数值
     *
     * @param params 参数 Map（由 getParams 获取）
     * @param key    参数名
     * @return 参数值（不存在返回 null）
     */
    public Object getParam(Map<String, Object> params, String key) {
        return params != null ? params.get(key) : null;
    }

    /**
     * 获取调用方服务标识
     */
    public String getServiceId(JWT jwt) {
        Object svc = jwt.getPayload("svc");
        return svc != null ? svc.toString() : (String) jwt.getPayload("sub");
    }
}
