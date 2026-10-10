package com.github.axinger.jdk21.dto;

/**
 * 03: 别再写可变 DTO 那套仪式
 * <p>
 * 旧写法: 四十行 getter、setter、equals、hashCode、toString、builder<br>
 * 新写法: 一行 record，不可变，线程安全，自动获得 equals/hashCode/toString
 *
 * @param id   客户 ID
 * @param name 客户名称
 * @param tier 客户等级
 */
public record CustomerDto(String id, String name, Tier tier) {
}
