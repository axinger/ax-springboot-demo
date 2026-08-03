package com.github.axinger.jackson.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.databind.annotation.JsonAppend;
import lombok.Data;

/**
 * 用户实体类，演示 Jackson 序列化时的附加属性功能。
 *
 * <p>使用 @Data（Lombok）自动生成 getter/setter/toString/equals/hashCode 等方法。</p>
 *
 * ObjectMapper mapper = new ObjectMapper();
 *
 * JacksonUser user = new JacksonUser();
 * user.setName("张三");
 * user.setAge(28);
 * user.setEmail("zhangsan@example.com");
 * user.setPassword("123456");
 *
 * String json = mapper.writerFor(JacksonUser.class).writeValueAsString(user);
 * System.out.println(json);
 *
 *
 * {
 *   "name": "张三",
 *   "age": 28,
 *   "email": "zhangsan@example.com",
 *   "password": "123456",
 *   "version": null,
 *   "traceId": null,
 *   "timestamp": null
 * }
 *
 *
 * String json = mapper.writerFor(JacksonUser.class)
 *         .withAttribute("version", "1.0")
 *         .withAttribute("traceId", "abc-123-def")
 *         .withAttribute("timestamp", "2026-08-03 23:55:00")
 *         .writeValueAsString(user);
 */
@Data
// @JsonAppend 用于在 JSON 序列化输出的末尾（对象尾部）自动追加额外属性，
// 无需在类中显式定义这些字段。常用于统一添加元数据信息。
//
// attrs 参数：声明要追加的属性名称，序列化时值为 null（需配合 VirtualPropertyWriter 赋值）。
// 这里追加了三个通用元数据字段：
//   - version：接口版本号
//   - traceId：链路追踪ID，用于分布式系统中的请求追踪
//   - timestamp：时间戳，记录序列化发生的时间
@JsonAppend(attrs = {
        @JsonAppend.Attr(value = "version"),
        @JsonAppend.Attr(value = "traceId"),
        @JsonAppend.Attr(value = "timestamp")
})

// ===== 以下为 @JsonAppend 的另一种用法示例（已注释） =====
//
// props 参数：与 attrs 不同，props 可以为每个追加属性指定具体的值或序列化器。
//
// @JsonAppend(
//         props = {
//                 @JsonAppend.Prop(
//                         name = "timestamp",
//                         // value 指定属性的默认值（此处为字符串 "now()"）
//                         value = ToStringSerializer.class,
//                         // valueSerializer 指定该属性值的序列化器，
//                         // ToStringSerializer 会将值调用 toString() 后输出
//                         valueSerializer = ToStringSerializer.class,
//                         // 也可以通过表达式动态计算值（需自定义实现）
//                         value = "now()"
//                 ),
//                 @JsonAppend.Prop(
//                         name = "processed",
//                         // value 指定序列化器类型
//                         value = BooleanSerializer.class,
//                         // namespace 用于对属性进行分组/命名空间隔离，
//                         // 可实现不同场景下追加不同的属性集合
//                         namespace = MyNamespace.class
//                 )
//         }
// )
public class JacksonUser {

    // @JsonPropertyDescription：为该字段添加描述信息，
    // 主要用于 JSON Schema 生成时作为字段的说明文档，不影响序列化/反序列化行为
    @JsonPropertyDescription("用户全局唯一标识，由系统分配")
    private String name;

    private Integer age;

    @JsonPropertyDescription("用户电子邮箱，用于接收通知")
    public String email;

    private String password;
}