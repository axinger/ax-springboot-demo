package com.github.axinger.auth.service.apikey;

import cn.hutool.core.util.HexUtil;
import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * API Key 服务间认证工具类
 *
 * <p>基于 HMAC-SHA256 签名的一次性认证方案：</p>
 *
 * <p><b>请求方（A 服务）签名：</b></p>
 * <pre>
 * signature = HMAC-SHA256(apiSecret, apiKey + timestamp)
 * 请求头：
 *   X-Api-Key:    {apiKey}
 *   X-Timestamp:  {当前毫秒时间戳}
 *   X-Signature:  {signature 的 Hex 字符串}
 * </pre>
 *
 * <p><b>验证方（B 服务）校验：</b></p>
 * <ol>
 *   <li>根据 apiKey 查找对应 apiSecret</li>
 *   <li>校验 timestamp 是否在允许的时间容差内（防重放）</li>
 *   <li>用 apiKey + timestamp 重新计算签名，比对是否一致</li>
 * </ol>
 */
public class ApiKeyServiceAuthUtil {

    private final ApiKeyServiceAuthProperties properties;

    /** apiKey → TrustedService 的快速查找缓存 */
    private final Map<String, ApiKeyServiceAuthProperties.TrustedService> serviceCache = new ConcurrentHashMap<>();

    public ApiKeyServiceAuthUtil(ApiKeyServiceAuthProperties properties) {
        this.properties = properties;
        rebuildCache();
    }

    /**
     * 重建信任服务缓存（可在运行时刷新）
     */
    public void rebuildCache() {
        serviceCache.clear();
        List<ApiKeyServiceAuthProperties.TrustedService> services = properties.getTrustedServices();
        if (services != null) {
            for (ApiKeyServiceAuthProperties.TrustedService service : services) {
                if (service.getKey() != null) {
                    serviceCache.put(service.getKey(), service);
                }
            }
        }
    }

    /**
     * 生成签名（A 服务调用时使用）
     *
     * @param apiKey    调用方 API Key
     * @param apiSecret 调用方 API Secret
     * @param timestamp 当前时间戳（毫秒）
     * @return Hex 格式的签名字符串
     */
    public String generateSignature(String apiKey, String apiSecret, long timestamp) {
        // 签名内容 = apiKey + timestamp
        String signContent = apiKey + timestamp;
        HMac hmac = new HMac(HmacAlgorithm.HmacSHA256, apiSecret.getBytes(StandardCharsets.UTF_8));
        byte[] signBytes = hmac.digest(signContent.getBytes(StandardCharsets.UTF_8));
        return HexUtil.encodeHexStr(signBytes);
    }

    /**
     * 校验请求签名（B 服务拦截器调用）
     *
     * @param apiKey    请求头中的 API Key
     * @param timestamp 请求头中的时间戳
     * @param signature 请求头中的签名
     * @return 校验通过返回对应 TrustedService，失败返回 null
     */
    public ApiKeyServiceAuthProperties.TrustedService verify(String apiKey, String timestamp, String signature) {
        // 1. 参数非空校验
        if (apiKey == null || timestamp == null || signature == null) {
            return null;
        }

        // 2. 查找调用方配置
        ApiKeyServiceAuthProperties.TrustedService service = serviceCache.get(apiKey);
        if (service == null) {
            return null; // 未知的 apiKey
        }

        // 3. 校验时间戳（防重放攻击）
        long ts;
        try {
            ts = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            return null;
        }
        long now = System.currentTimeMillis();
        long toleranceMs = properties.getTimestampTolerance() * 1000;
        if (Math.abs(now - ts) > toleranceMs) {
            return null; // 时间戳超出容忍范围
        }

        // 4. 重新计算签名并比对
        String expectedSignature = generateSignature(apiKey, service.getSecret(), ts);
        // 常量时间比较，防时序攻击
        if (!constantTimeEquals(expectedSignature, signature)) {
            return null;
        }

        return service;
    }

    /**
     * 常量时间字符串比较（防时序攻击）
     */
    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return a == b;
        }
        byte[] aBytes = a.getBytes(StandardCharsets.UTF_8);
        byte[] bBytes = b.getBytes(StandardCharsets.UTF_8);
        if (aBytes.length != bBytes.length) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < aBytes.length; i++) {
            result |= aBytes[i] ^ bBytes[i];
        }
        return result == 0;
    }

    /**
     * 获取信任的服务数量（用于监控/检查）
     */
    public int getTrustedServiceCount() {
        return serviceCache.size();
    }
}
