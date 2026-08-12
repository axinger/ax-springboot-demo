package com.github.axinger.api.payment.config;

import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.sign.template.SaSignUtil;
import cn.hutool.core.util.ObjUtil;
import com.axing.common.json.util.JsonUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.github.axinger.api.payment.properties.PaymentApiProperties;
import feign.RequestInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;


@Slf4j
public class PaymentConfig {


    @Bean
//    @RefreshScope
    public RequestInterceptor paymentOrderInterceptor(PaymentApiProperties paymentApiProperties) {
        return template -> {
            String path = template.path();


            Map<String, Collection<String>> headers = template.headers();
            Collection<String> authorization = headers.get("Authorization");
            log.info("openfeign拦截器:authorization={}", authorization);
            if (ObjUtil.isNotEmpty(authorization)) {
                template.removeHeader("Authorization");
                for (String string : authorization) {
                    if (!string.startsWith("Bearer ")) {
                        template.header("Authorization", "Bearer " + string);
                    }
                }
            }


            String url = paymentApiProperties.getPayment().getUrl();

            log.info("openfeign拦截器:url={},path={}", url, path);
            template.target(url);

            //            template.header("Authorization", "Bearer " + "Refund");
            //            String url = template.url();
            //            String originalPath = template.path();
            //            template.uri(contextPath+url + originalPath);

            Map<String, Object> paramsMap = new HashMap<>();

            // 1. 提取 GET 请求的 Query 参数
            if (template.queries() != null) {
                template.queries().forEach((key, values) -> {
                    if (values != null && !values.isEmpty()) {
                        paramsMap.put(key, values.iterator().next());
                    }
                });
            }

            // 2. 提取 POST 请求的 Body 参数（JSON）
            if (template.body() != null && template.body().length > 0) {
                try {
                    String bodyStr = new String(template.body(), StandardCharsets.UTF_8);
                    Map<String, Object> bodyMap = JsonUtil.DEFAULT.toBean(bodyStr, new TypeReference<>() {
                    });
                    if (bodyMap != null) {
                        paramsMap.putAll(bodyMap);
                    }
                } catch (Exception e) {
                    // 如果 Body 不是 JSON 格式，忽略解析异常
                }
            }

            // 3. 【核心】使用 Sa-Token 生成签名，并直接追加到 URL 的 Query 参数中
            // addSignParamsAndJoin 会自动加入 timestamp, nonce, sign 并返回拼接好的字符串
//                String signParamStr = SaSignUtil.addSignParamsAndJoin(paramsMap);
            Map<String, Object> signParams = SaSignUtil.addSignParams(paramsMap);

            SaTokenConfig saTokenConfig = new SaTokenConfig();


            // 创建签名示例：指定使用 xm-shop 的 secret-key 和 md5 算法
//                String signParamStr = SaSignMany.getSignTemplate("xm-shop").addSignParamsAndJoin(paramsMap);
            // 将生成的签名参数拼接到请求 URL 后面
            // 如果原 URL 已经有参数，Sa-Token 会自动处理 '&' 拼接
//                template.uri(template.url() + "?" + signParamStr);

            // 3. 【核心修正】使用 Sa-Token 生成签名参数 Map（不直接拼接字符串）
//            Map<String, Object> signParams = SaSignMany.getSignTemplate("xm-shop").addSignParams(paramsMap);

            // 4. 【安全拼接】使用 Feign 原生 API 逐个追加到 URL 参数中
            // Feign 底层会自动判断使用 '?' 还是 '&'，彻底避免拼接错误
            signParams.forEach((key, value) ->
                    template.query(key, value.toString())
            );

        };
    }
}
