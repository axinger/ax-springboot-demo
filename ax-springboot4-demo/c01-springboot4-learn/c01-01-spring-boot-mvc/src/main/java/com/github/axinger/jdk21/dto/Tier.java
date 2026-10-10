package com.github.axinger.jdk21.dto;

/**
 * 03: 别再写可变 DTO 那套仪式
 * <p>
 * 用 enum 表达有限的等级，用 record 表达不可变的数据。
 * 四十行 getter/setter/equals/hashCode 只为三个值？不需要。
 */
public enum Tier {
    STANDARD,
    PREMIUM,
    ENTERPRISE
}
