package com.github.axinger.generic;

import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.TypeReference;
import com.google.common.reflect.TypeToken;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 泛型（Generic）合并测试。
 * <p>
 * 合并来源：
 * <ul>
 *     <li>{@code GenericTest} —— Guava TypeToken + ParameterizedType 反射，解析 Map/List 泛型参数，
 *         键和值均从 text 转换而来（text 既作键也作值）。</li>
 *     <li>{@code 泛型Tests} —— 泛型方法签名（testA/testB/testC/testD）、Guava TypeToken
 *         与 fastjson2 TypeReference 两种反序列化方式，以及另一种 text→Map/List 转换（固定键 "key"，值使用 text）。</li>
 * </ul>
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SuppressWarnings({"all"})
public class GenericTests {

    // ──────────────────────── 转换工具（来源：GenericTest，键和值均使用 text） ────────────────────────

    /** 通用泛型转换：使用 text 同时作为键和值的输入来源 */
    public static <T> T parseFromTextBoth(String text, TypeToken<T> typeToken) {
        Type type = typeToken.getType();
        if (type instanceof ParameterizedType) {
            ParameterizedType pType = (ParameterizedType) type;
            Class<?> rawType = (Class<?>) pType.getRawType();
            Type[] typeArgs = pType.getActualTypeArguments();

            if (rawType == Map.class) {
                return handleMapBoth(text, typeArgs);
            } else if (rawType == List.class) {
                return handleList(text, typeArgs[0]);
            }
        } else if (type instanceof Class) {
            Class<?> clazz = (Class<?>) type;
            return (T) convertBasicType(text, clazz);
        }
        throw new IllegalArgumentException("Unsupported type: " + type);
    }

    private static <T> T handleMapBoth(String text, Type[] typeArgs) {
        try {
            Map<Object, Object> map = new HashMap<>();
            // 键和值均使用 text 作为输入，根据泛型类型动态转换
            Object key = convertBasicType(text, (Class<?>) typeArgs[0]);
            Object value = convertBasicType(text, (Class<?>) typeArgs[1]);
            map.put(key, value);
            return (T) map;
        } catch (Exception e) {
            throw new IllegalArgumentException("Map conversion failed: " + e.getMessage());
        }
    }

    // ──────────────────────── 转换工具（来源：泛型Tests，固定键 "key"，值使用 text） ────────────────────────

    /** 通用泛型转换：固定键为 "key"，值根据泛型参数转换 */
    public static <T> T parseFromTextValue(String text, TypeToken<T> typeToken) {
        Type type = typeToken.getType();
        if (type instanceof ParameterizedType) {
            ParameterizedType pType = (ParameterizedType) type;
            Class<?> rawType = (Class<?>) pType.getRawType();
            Type[] typeArgs = pType.getActualTypeArguments();

            // 处理 Map 类型
            if (rawType == Map.class) {
                return handleMapValue(text, typeArgs);
            }
            // 处理 List 类型
            else if (rawType == List.class) {
                return handleList(text, typeArgs[0]);
            }
            // 其他集合或自定义类型可在此扩展
        }
        // 处理非泛型类型（如直接返回 String、Integer 等）
        else if (type instanceof Class) {
            Class<?> clazz = (Class<?>) type;
            return (T) convertBasicType(text, clazz);
        }
        throw new IllegalArgumentException("Unsupported type: " + type);
    }

    private static <T> T handleMapValue(String text, Type[] typeArgs) {
        try {
            // 假设固定键为 "key"，值根据泛型参数转换
            Map<Object, Object> map = new HashMap<>();
            Object key = convertBasicType("key", (Class<?>) typeArgs[0]); // 键类型转换
            Object value = convertBasicType(text, (Class<?>) typeArgs[1]); // 值类型转换
            map.put(key, value);
            return (T) map;
        } catch (Exception e) {
            throw new IllegalArgumentException("Map conversion failed: " + e.getMessage());
        }
    }

    // ──────────────────────── 共享工具方法 ────────────────────────

    private static <T> T handleList(String text, Type elementType) {
        try {
            List<Object> list = new ArrayList<>();
            Object element = convertBasicType(text, (Class<?>) elementType); // 元素类型转换
            list.add(element);
            return (T) list;
        } catch (Exception e) {
            throw new IllegalArgumentException("List conversion failed: " + e.getMessage());
        }
    }

    // 增强的基本类型转换方法
    private static <T> T convertBasicType(String text, Class<T> targetType) {
        try {
            if (targetType == String.class) {
                return targetType.cast(text);
            } else if (targetType == Integer.class || targetType == int.class) {
                return targetType.cast(Integer.parseInt(text));
            } else if (targetType == Long.class || targetType == long.class) {
                return targetType.cast(Long.parseLong(text));
            } else if (targetType == Boolean.class || targetType == boolean.class) {
                return targetType.cast(Boolean.parseBoolean(text));
            } else {
                throw new UnsupportedOperationException("Unsupported type: " + targetType);
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Cannot convert '" + text + "' to " + targetType.getSimpleName()
            );
        }
    }

    // ──────────────────────── 泛型方法签名（来源：泛型Tests） ────────────────────────

    public <T> T testA(T t) {
        return t;
    }

    public <T> T testB(Class<T> t) {
        return null;
    }

    public <T> T testC(Type t) {
        return null;
    }

    public <T> T testD(Type t) {
        return null;
    }

    // ──────────────────────── 测试用例 ────────────────────────

    /**
     * 来源：GenericTest#test2
     * Guava TypeToken + ParameterizedType 反射，键和值均使用 text 转换（text 既作键也作值）。
     */
    @Test
    @Order(1)
    @DisplayName("TypeToken 反射解析 Map/List（键值均使用 text 转换）")
    public void typeTokenReflectionFromText() {
        // 测试 Map<Integer, Integer>（键和值均为 Integer）
        Map<Integer, Integer> map1 = parseFromTextBoth("123", new TypeToken<Map<Integer, Integer>>() {
        });
        System.out.println("Map<Integer, Integer>: " + map1); // 输出: {123=123}

        // 测试 Map<String, String>（键和值均为 String）
        Map<String, String> map2 = parseFromTextBoth("value", new TypeToken<Map<String, String>>() {
        });
        System.out.println("Map<String, String>: " + map2); // 输出: {value=value}
    }

    /**
     * 来源：泛型Tests#test1
     * 泛型方法签名演示 + fastjson2 TypeReference + TypeToken 使用方式。
     */
    @Test
    @Order(2)
    @DisplayName("泛型方法签名与 fastjson2 TypeReference / Guava TypeToken")
    public void genericMethodAndTypeReference() {
        // 泛型方法签名：泛型参数、Class、Type 的使用
        String test = testA("123");
        Long test1 = testA(1L);

        Integer i = testB(Integer.class);
        String str = testB(String.class);

//        List<String> list = testC(Map<String,String>.class);

        // fastjson2 TypeReference：反序列化泛型集合
        JSONObject.parseObject("", new TypeReference<List<String>>() {
        });

        JSONObject.parseObject("", Type.class, (com.alibaba.fastjson2.JSONReader.Feature) null);

        // Guava TypeToken：获取泛型类型
        TypeToken<Map<String, String>> typeToken = new TypeToken<Map<String, String>>() {
        };
        Type type = typeToken.getType();
        System.out.println("typeToken.getType() = " + type);
    }

    /**
     * 来源：泛型Tests#test44
     * 固定键 "key"、值使用 text 的转换，以及直接返回基本类型。
     */
    @Test
    @Order(3)
    @DisplayName("TypeToken 转换 Map/List/基本类型（固定键 key，值使用 text）")
    public void typeTokenMapListConversion() {
        // 测试 Map<String, String>
        Map<String, String> map1 = parseFromTextValue("value", new TypeToken<Map<String, String>>() {
        });
        System.out.println("Map<String, String>: " + map1); // 输出: {key=value}

        // 测试 Map<Integer, Integer>
        Map<Integer, Integer> map2 = parseFromTextValue("123", new TypeToken<Map<Integer, Integer>>() {
        });
        System.out.println("Map<Integer, Integer>: " + map2); // 输出: {123=123}

        // 测试 List<String>
        List<String> list1 = parseFromTextValue("hello", new TypeToken<List<String>>() {
        });
        System.out.println("List<String>: " + list1); // 输出: [hello]

        // 测试 List<Integer>
        List<Integer> list2 = parseFromTextValue("456", new TypeToken<List<Integer>>() {
        });
        System.out.println("List<Integer>: " + list2); // 输出: [456]

        // 测试直接返回 Integer
        Integer num = parseFromTextValue("789", new TypeToken<Integer>() {
        });
        System.out.println("Integer: " + num); // 输出: 789
    }
}
