package com.github.axinger.jackson;

import com.axing.common.json.util.JsonUtil;
import com.github.axinger.jackson.model.SysPerson3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SysPerson3 测试类 —— 演示自定义反序列化器 {@code @JsonDeserialize(using = SysPerson2DetailJsonDeserializer.class)} 的特性：
 *
 * <p>自定义反序列化器 {@link SysPerson3.SysPerson2DetailJsonDeserializer} 支持三种输入格式：
 * <ol>
 *   <li>原生 JSON 数组（{@code [...]}） → 直接解析为 {@code List<SysPerson2Detail>}</li>
 *   <li>字符串类型的 JSON（转义后的 {@code "[...]"}）→ 识别为字符串后，通过 {@code JsonUtil} 二次解析</li>
 *   <li>{@code null} / 空字符串 → 返回 {@code Collections.emptyList()}</li>
 * </ol>
 */
@DisplayName("SysPerson3 - 自定义反序列化器 @JsonDeserialize 特性测试")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class SysPerson3Test {

    // ==================== 1. 原生 JSON 数组反序列化 ====================

    /**
     * 特性1：当 JSON 中 detail 字段是原生数组时，
     * {@code currentToken() == JsonToken.START_ARRAY} 分支命中，直接 {@code p.readValueAs(TYPE_REF)} 解析。
     */
    @Test
    @Order(1)
    @DisplayName("1. 反序列化：原生 JSON 数组 → 直接解析为 List<SysPerson2Detail>")
    public void test_deserialize_from_native_array() {
        String json = """
                {
                  "name": "张三",
                  "age": 30,
                  "detail": [
                    {"address": "北京", "phone": "13800138000", "email": "zhang@example.com"},
                    {"address": "上海", "phone": "13900139000", "email": "zhang2@example.com"}
                  ]
                }
                """;

        SysPerson3 person = JsonUtil.DEFAULT.toBean(json, SysPerson3.class);

        assertNotNull(person, "反序列化结果不应为 null");
        assertEquals("张三", person.getName());
        assertEquals(30, person.getAge());

        List<SysPerson3.SysPerson2Detail> details = person.getDetail();
        assertNotNull(details, "detail 列表不应为 null");
        assertEquals(2, details.size(), "应有 2 条明细");

        assertEquals("北京", details.get(0).getAddress());
        assertEquals("13800138000", details.get(0).getPhone());
        assertEquals("zhang@example.com", details.get(0).getEmail());

        assertEquals("上海", details.get(1).getAddress());
        assertEquals("13900139000", details.get(1).getPhone());
        assertEquals("zhang2@example.com", details.get(1).getEmail());

        System.out.println("test_deserialize_from_native_array → " + person);
    }

    // ==================== 2. 字符串类型的 JSON 反序列化 ====================

    /**
     * 特性2：当 JSON 中 detail 字段是一个字符串（转义后的 JSON 数组）时，
     * {@code currentToken()} 不是 {@code START_ARRAY}，进入字符串分支，
     * 通过 {@code p.getValueAsString()} 提取字符串后，调 {@code JsonUtil#toBean} 二次解析。
     */
    @Test
    @Order(2)
    @DisplayName("2. 反序列化：字符串类型的 JSON（转义格式）→ JsonUtil 二次解析 List<SysPerson2Detail>")
    public void test_deserialize_from_escaped_json_string() {
        // detail 的值是一个转义后的 JSON 字符串（数据库里常存这种格式）
        String json = """
                {
                  "name": "李四",
                  "age": 25,
                  "detail": "[{\\"address\\":\\"广州\\",\\"phone\\":\\"13700137000\\",\\"email\\":\\"li@example.com\\"}]"
                }
                """;

        SysPerson3 person = JsonUtil.DEFAULT.toBean(json, SysPerson3.class);

        assertNotNull(person);
        assertEquals("李四", person.getName());
        assertEquals(25, person.getAge());

        List<SysPerson3.SysPerson2Detail> details = person.getDetail();
        assertNotNull(details, "字符串反序列化后的 detail 不应为 null");
        assertEquals(1, details.size(), "应有 1 条明细");
        assertEquals("广州", details.get(0).getAddress());
        assertEquals("13700137000", details.get(0).getPhone());
        assertEquals("li@example.com", details.get(0).getEmail());

        System.out.println("test_deserialize_from_escaped_json_string → " + person);
    }

    // ==================== 3. null / 空字符串 → 空列表 ====================

    /**
     * 特性3a：当 JSON 中 detail 字段为 {@code null} 时，
     * Jackson 的默认 null 处理机制会直接将该字段设为 {@code null}，<b>不会调用</b>自定义反序列化器。
     * 因此 deserializer 内部 {@code value == null} 的那段逻辑实际上是不可达的（对 JSON null 而言）。
     * <p>
     * 这是使用自定义反序列化器时常见的认知陷阱：{@code null} 的 JSON 值由 Jackson 框架层直接处理，
     * 只有非 null 值（如字符串）才会进入自定义 deserialize 方法。
     */
    @Test
    @Order(3)
    @DisplayName("3. 反序列化：JSON null → Jackson 直接映射为字段 null（不经过自定义反序列化器）")
    public void test_deserialize_json_null_becomes_null_field() {
        String json = """
                {
                  "name": "王五",
                  "age": 40,
                  "detail": null
                }
                """;

        SysPerson3 person = JsonUtil.DEFAULT.toBean(json, SysPerson3.class);

        assertNotNull(person);
        assertNull(person.getDetail(), "JSON null 由 Jackson 直接映射为字段 null，不经过自定义反序列化器");

        System.out.println("test_deserialize_json_null_becomes_null_field → " + person);
    }

    /**
     * 特性3b：当 JSON 中 detail 字段为空字符串时，
     * {@code value.trim().isEmpty()} 为 true，返回 {@code Collections.emptyList()}。
     */
    @Test
    @Order(4)
    @DisplayName("4. 反序列化：空字符串 → 返回 Collections.emptyList()")
    public void test_deserialize_empty_string_detail_returns_empty_list() {
        String json = """
                {
                  "name": "赵六",
                  "age": 35,
                  "detail": ""
                }
                """;

        SysPerson3 person = JsonUtil.DEFAULT.toBean(json, SysPerson3.class);

        assertNotNull(person);
        assertNotNull(person.getDetail(), "空字符串应反序列化为空列表而非 null");
        assertTrue(person.getDetail().isEmpty(), "空字符串对应的 detail 应为空列表");

        System.out.println("test_deserialize_empty_string_detail_returns_empty_list → " + person);
    }

    // ==================== 4. 完全省略 detail 字段 ====================

    /**
     * 特性4：当 JSON 中根本没有 detail 字段时，Jackson 默认行为，不调用自定义反序列化器，detail 为 null。
     */
    @Test
    @Order(5)
    @DisplayName("5. 反序列化：省略 detail 字段 → Jackson 默认赋值为 null")
    public void test_deserialize_absent_detail_field() {
        String json = """
                {
                  "name": "孙七",
                  "age": 28
                }
                """;

        SysPerson3 person = JsonUtil.DEFAULT.toBean(json, SysPerson3.class);

        assertNotNull(person);
        assertEquals("孙七", person.getName());
        assertNull(person.getDetail(), "未传 detail 字段时，Jackson 默认赋值为 null");

        System.out.println("test_deserialize_absent_detail_field → " + person);
    }

    // ==================== 5. 序列化行为 ====================

    /**
     * 特性5a：序列化时，detail 字段未标注 {@code @JsonSerialize}（{@code SysPerson2DetailJsonSerializer} 未注册到字段），
     * 因此以原生 JSON 数组形式输出（非字符串化）。
     */
    @Test
    @Order(6)
    @DisplayName("6. 序列化：detail 未标注 @JsonSerialize → 原生 JSON 数组格式输出")
    public void test_serialize_detail_as_array() {
        SysPerson3 person = new SysPerson3();
        person.setName("周八");
        person.setAge(33);

        SysPerson3.SysPerson2Detail detail1 = new SysPerson3.SysPerson2Detail();
        detail1.setAddress("深圳");
        detail1.setPhone("13600136000");
        detail1.setEmail("zhou@example.com");
        person.setDetail(List.of(detail1));

        String json = JsonUtil.DEFAULT.toJsonStr(person);

        assertNotNull(json);
        // 未使用 @JsonSerializer，所以 detail 以原生数组形式序列化
        assertTrue(json.contains("\"detail\""), "序列化结果应包含 detail 字段");
        assertTrue(json.contains("深圳"), "序列化结果应包含 address 信息");
        // 不应是被转义的字符串形式
        assertTrue(json.contains("[{") || json.contains("[ {"),
                "序列化结果中 detail 应为原生 JSON 数组格式，而非字符串");

        System.out.println("test_serialize_detail_as_array → " + json);
    }

    /**
     * 特性5b：序列化时 detail 为 null → 输出 null（jsonSerialize 走 null 分支，writeNull）
     */
    @Test
    @Order(7)
    @DisplayName("7. 序列化：detail 为 null → 输出 \"detail\":null")
    public void test_serialize_null_detail() {
        SysPerson3 person = new SysPerson3();
        person.setName("吴九");
        person.setAge(22);
        // 不设置 detail

        String json = JsonUtil.DEFAULT.toJsonStr(person);

        assertNotNull(json);
        assertTrue(json.contains("\"detail\":null"), "未设置的 detail 序列化应输出 null");

        System.out.println("test_serialize_null_detail → " + json);
    }

    // ==================== 6. 综合场景：round-trip 往返一致性 ====================

    /**
     * 特性6：序列化（原生数组）后再反序列化回来，验证 round-trip 一致性。
     * 体现了自定义反序列化器对原生数组格式的完整支持。
     */
    @Test
    @Order(8)
    @DisplayName("8. Round-trip：序列化（原生数组）→ 反序列化 → 数据往返一致")
    public void test_round_trip_with_native_array() {
        // 构造原始对象
        SysPerson3 original = new SysPerson3();
        original.setName("郑十");
        original.setAge(45);

        SysPerson3.SysPerson2Detail d1 = new SysPerson3.SysPerson2Detail();
        d1.setAddress("杭州");
        d1.setPhone("13500135000");
        d1.setEmail("zheng@example.com");

        SysPerson3.SysPerson2Detail d2 = new SysPerson3.SysPerson2Detail();
        d2.setAddress("成都");
        d2.setPhone("13300133000");
        d2.setEmail("zheng2@example.com");

        original.setDetail(List.of(d1, d2));

        // 序列化 → 反序列化 → 验证一致性
        String json = JsonUtil.DEFAULT.toJsonStr(original);
        System.out.println("round-trip json = " + json);

        SysPerson3 restored = JsonUtil.DEFAULT.toBean(json, SysPerson3.class);

        assertEquals(original.getName(), restored.getName());
        assertEquals(original.getAge(), restored.getAge());
        assertNotNull(restored.getDetail());
        assertEquals(2, restored.getDetail().size());
        assertEquals("杭州", restored.getDetail().get(0).getAddress());
        assertEquals("13500135000", restored.getDetail().get(0).getPhone());
        assertEquals("zheng@example.com", restored.getDetail().get(0).getEmail());
        assertEquals("成都", restored.getDetail().get(1).getAddress());

        System.out.println("test_round_trip_with_native_array → 往返一致 ✓");
    }
}
