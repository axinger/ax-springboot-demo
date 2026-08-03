package com.axing.common.json.util;

import com.axing.common.json.model.DateTimeFormatterUtil;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.SneakyThrows;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * 继承可以调用 ObjectMapper的writeValueAsString()
 */
//public class JsonUtil extends ObjectMapper {
public class JsonUtil {

    // 静态常量，支持 JsonUtil.DEFAULT.DEFAULT.toBean(...) 调用方式
    /**
     * 调试场景，需要看全量字段
     * 序列化所有属性，包括 null 值和空值
     * 示例：{"name": "张三", "age": null, "tags": []}
     */
    public static final JsonUtil DEFAULT = new JsonUtil(JsonInclude.Include.ALWAYS);

    /**
     * 最常用，接口返回时过滤掉 null 字段
     * 序列化时忽略值为 null 的属性
     * 示例：{"name": "张三"}  （age 为 null 时不输出）
     */
    public static final JsonUtil NON_NULL = new JsonUtil(JsonInclude.Include.NON_NULL);

    /**
     * 表单提交、创建请求，空字符串和空集合也不需要
     * 序列化时忽略值为 null 或 "空" 的属性
     * "空" 的定义：
     * - String: ""（空字符串）
     * - Collection/Map: isEmpty() == true
     * - Array: length == 0
     * 示例：{"name": "张三"}  （age 为 null、tags 为空集合时都不输出）
     */
    public static final JsonUtil NON_EMPTY = new JsonUtil(JsonInclude.Include.NON_EMPTY);

    /**
     * 更新操作（PATCH），只传有变化的字段
     * 序列化时忽略值为默认值的属性
     * 默认值规则：
     * - 基本类型（int、boolean、long等）：0、false、0L 等
     * - 引用类型（Integer、String、List等）：null
     * - 注意：空字符串("")和空集合([])在某些 Jackson 版本中也可能被过滤
     * 示例：User 中 age=null、score=0、enabled=false 时这些字段不输出
     */
    public static final JsonUtil NON_DEFAULT = new JsonUtil(JsonInclude.Include.NON_DEFAULT);

    /**
     * 配合 Optional 使用，函数式编程风格
     * 序列化时忽略 Optional.empty() 的属性（Java 8+）
     * 适用于属性类型为 java.util.Optional 的场景
     * 示例：Optional<String> nickname = Optional.empty() 时不输出该字段
     */
    public static final JsonUtil NON_ABSENT = new JsonUtil(JsonInclude.Include.NON_ABSENT);

    /**
     * 内部持有的 ObjectMapper 实例
     */
    private final ObjectMapper mapper;

    /**
     * 私有构造函数，根据 Include 策略创建 ObjectMapper
     */
    private JsonUtil(JsonInclude.Include incl) {
        this.mapper = new ObjectMapper();
        // 配置序列化策略
        this.mapper.setSerializationInclusion(incl);

        // 反序列化时，遇到未知属性不报错
        this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        // 空对象时不抛异常
        this.mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);

        // 日期不以时间戳形式输出
        this.mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        this.mapper.setDateFormat(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));

        // 时区和语言设置
        this.mapper.setLocale(Locale.CHINA);
        this.mapper.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));

        // Map 按 key 字母顺序排序
        this.mapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);

        // 注册 JavaTimeModule，自定义 LocalDateTime 序列化/反序列化格式
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(LocalDateTime.class,
                new LocalDateTimeSerializer(DateTimeFormatter.ofPattern(DateTimeFormatterUtil.dateFormat)));
        javaTimeModule.addDeserializer(LocalDateTime.class,
                new LocalDateTimeDeserializer(DateTimeFormatter.ofPattern(DateTimeFormatterUtil.dateFormat)));
        this.mapper.registerModule(javaTimeModule);
    }

    /**
     * 对象转 JSON 字符串，返回 string 或 null
     */
    @SneakyThrows
    public String toJsonStr(Object value) {
        return this.mapper.writeValueAsString(value);
    }

    /**
     * 对象转 JSON 字符串（别名方法）
     */
    @SneakyThrows
    public String toJson(Object value) {
        return this.mapper.writeValueAsString(value);
    }

    /**
     * 对象转格式化 JSON 字符串（带缩进美化）
     */
    @SneakyThrows
    public String toPrettyPrinterJson(Object value) {
        return this.mapper.writerWithDefaultPrettyPrinter().writeValueAsString(value);
    }

    /**
     * JSON 字符串转对象
     */
    @SneakyThrows
    public <T> T toBean(String content, Class<T> valueType) {
        return this.mapper.readValue(content, valueType);
    }

    /**
     * JSON 字符串转对象（支持泛型引用）
     */
    @SneakyThrows
    public <T> T toBean(String str, TypeReference<T> valueTypeRef) {
        return this.mapper.readValue(str, valueTypeRef);
    }

    /**
     * JSON 字符串转 List 对象
     */
    @SneakyThrows
    public <T> List<T> toBeanList(String str, Class<T> valueType) {
        JavaType listType = this.mapper.getTypeFactory().constructCollectionType(List.class, valueType);
        return this.mapper.readValue(str, listType);
    }


    public <T> T convertValue(Object fromValue, Class<T> toValueType)
            throws IllegalArgumentException {
        return mapper.convertValue(fromValue, toValueType);
    }

    public <T> T convertValue(Object fromValue, TypeReference<T> toValueTypeRef)
            throws IllegalArgumentException {
        return mapper.convertValue(fromValue, toValueTypeRef);
    }

    public <T> T convertValue(Object fromValue, JavaType toValueType)
            throws IllegalArgumentException {
        return mapper.convertValue(fromValue, toValueType);
    }

    public ObjectMapper getMapper() {
        return this.mapper;
    }
}