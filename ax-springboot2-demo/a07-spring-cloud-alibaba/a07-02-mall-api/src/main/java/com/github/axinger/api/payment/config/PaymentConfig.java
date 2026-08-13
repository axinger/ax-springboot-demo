package com.github.axinger.api.payment.config;

import cn.dev33.satoken.sign.template.SaSignMany;
import com.axing.common.json.util.JsonUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.github.axinger.api.payment.properties.PaymentApiProperties;
import feign.RequestInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;


@Slf4j
public class PaymentConfig {


    @Bean
    public RequestInterceptor paymentConfigRequestInterceptor(PaymentApiProperties paymentApiProperties) {
        return template -> {
            // URL 由 @FeignClient(url = "${call-api.payment.url}") 配置，拦截器只负责签名

            String url = paymentApiProperties.getPayment().getUrl();
            template.target(url);

            // 2. 收集所有参数（Query + Body）用于签名计算
            Map<String, Object> paramsMap = new HashMap<>();

            // 提取 GET 请求的 Query 参数
            if (template.queries() != null) {
                template.queries().forEach((key, values) -> {
                    if (values != null && !values.isEmpty()) {
                        paramsMap.put(key, values.iterator().next());
                    }
                });
            }

            // 提取 POST 请求的 Body 参数（JSON）
            if (template.body() != null && template.body().length > 0) {
                try {
                    String bodyStr = new String(template.body(), StandardCharsets.UTF_8);
                    Map<String, Object> bodyMap = JsonUtil.DEFAULT.toBean(bodyStr, new TypeReference<>() {
                    });
                    if (bodyMap != null) {
                        paramsMap.putAll(bodyMap);
                    }
                } catch (Exception e) {
                    // Body 不是 JSON 格式，忽略
                }
            }

            // 3. 使用 Sa-Token 多应用签名（xm-shop 模板）
            Map<String, Object> signParams = SaSignMany
                    .getSignTemplate("xm-shop")
                    .addSignParams(paramsMap);

            // 4. 追加签名参数（timestamp, nonce, sign）
            // 注意：不需要清除原始参数，Sa-Token 的 checkRequest 会重新提取所有参数验证
            template.query("timestamp", String.valueOf(signParams.get("timestamp")));
            template.query("nonce", String.valueOf(signParams.get("nonce")));
            template.query("sign", String.valueOf(signParams.get("sign")));

            log.debug("签名已追加: timestamp={}, sign={}...",
                    signParams.get("timestamp"),
                    String.valueOf(signParams.get("sign")).substring(0, 10));
        };
    }
}
