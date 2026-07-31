package com.github.axinger.config;

import io.netty.util.concurrent.FastThreadLocal;

// 1. ThreadLocal 工具类
public class LoginIdHolder {

    private static final FastThreadLocal<String> HOLDER = new FastThreadLocal<>();

    public static void set(String loginId) {
        HOLDER.set(loginId);
    }

    public static String get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}