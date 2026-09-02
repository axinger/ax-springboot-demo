package com.github.axinger.model.dto;

import cn.hutool.core.util.StrUtil;

import java.util.List;

/**
 * 基础 DTO 抽象类 - 演示继承(Inheritance)的使用
 * <p>
 * 继承特点：
 * 1. 代码复用 - 子类继承父类的属性和方法
 * 2. 单继承 - Java 类只能继承一个父类
 * 3. 可以有构造函数
 * 4. 可以有实例变量
 * 5. 继承强调"是什么"（is-a 关系）
 */
public interface BaseDTO {


    String getId();

    default List<String> getName() {

        if (getId() == null) {
            return null;
        }

        return StrUtil.split(getId(), ',');
    }

}
