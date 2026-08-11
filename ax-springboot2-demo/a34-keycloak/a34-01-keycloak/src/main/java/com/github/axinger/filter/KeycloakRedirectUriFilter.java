package com.github.axinger.filter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * Keycloak 26+ 在回调 URL 中添加 iss（issuer）参数（遵循 RFC 9207）。
 * Keycloak Spring Boot adapter 21.0.1 在重构 redirect_uri 时会把 iss 参数拼进去，
 * 导致 Keycloak 服务端校验 redirect_uri 不匹配（"Incorrect redirect_uri"）。
 *
 * 此 Filter 在 adapter 处理回调前移除 iss 参数，保证 redirect_uri 与最初请求一致。
 */
public class KeycloakRedirectUriFilter implements javax.servlet.Filter {

    @Override
    public void doFilter(javax.servlet.ServletRequest request, javax.servlet.ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String iss = httpRequest.getParameter("iss");
        if (iss != null) {
            // 包装请求，移除 iss 参数
            HttpServletRequestWrapper wrappedRequest = new HttpServletRequestWrapper(httpRequest) {
                @Override
                public String getParameter(String name) {
                    if ("iss".equals(name)) {
                        return null;
                    }
                    return super.getParameter(name);
                }

                @Override
                public Map<String, String[]> getParameterMap() {
                    Map<String, String[]> map = new HashMap<>(super.getParameterMap());
                    map.remove("iss");
                    return map;
                }

                @Override
                public Enumeration<String> getParameterNames() {
                    return Collections.enumeration(getParameterMap().keySet());
                }

                @Override
                public String[] getParameterValues(String name) {
                    if ("iss".equals(name)) {
                        return null;
                    }
                    return super.getParameterValues(name);
                }

                @Override
                public String getQueryString() {
                    String qs = super.getQueryString();
                    if (qs == null) {
                        return null;
                    }
                    // 移除 iss=... 部分
                    return qs.replaceAll("&?iss=[^&]*", "").replaceFirst("^&", "");
                }
            };
            chain.doFilter(wrappedRequest, response);
        } else {
            chain.doFilter(request, response);
        }
    }
}
