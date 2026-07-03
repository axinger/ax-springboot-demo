package com.github.axinger.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Student 实体 — 演示 Redisson JSON 序列化
 *
 * <p>必要条件:
 * <ul>
 *   <li>实现 {@link Serializable} — Redisson 对象存储必须</li>
 *   <li>实现 {@link Comparable} — RSortedSet 排序必须</li>
 *   <li>{@link JsonFormat} — 控制 LocalDateTime 序列化格式</li>
 *   <li>{@link JsonIgnore} — 标记不序列化的字段</li>
 * </ul>
 */
@Data
public class Student implements Serializable, Comparable<Student> {

    private Long id;

    private String name;

    private Integer age;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime dateTime;

    @JsonIgnore
    private transient String tmpField;

    @Override
    public int compareTo(Student obj) {
        return this.getId().compareTo(obj.getId());
    }
}
