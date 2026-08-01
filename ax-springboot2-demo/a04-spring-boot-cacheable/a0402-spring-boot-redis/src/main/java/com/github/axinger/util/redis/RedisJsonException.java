package com.github.axinger.util.redis;

/**
 * Redis JSON 操作异常。
 *
 * <p>当以下情况时抛出：
 * <ul>
 *   <li>反序列化失败（JSON 格式损坏）</li>
 *   <li>Redis 连接异常</li>
 * </ul>
 *
 * <p>key 不存在时返回 {@code null}，不抛此异常。
 */
public class RedisJsonException extends RuntimeException {

    public RedisJsonException(String message) {
        super(message);
    }

    public RedisJsonException(String message, Throwable cause) {
        super(message, cause);
    }
}
