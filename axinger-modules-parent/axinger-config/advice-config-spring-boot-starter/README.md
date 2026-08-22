# advice-config-spring-boot-starter

全局异常处理配置启动器。

## 设计说明

### HTTP 200 + 业务码模式

本组件采用 **HTTP 状态码统一返回 200，业务状态码通过 Result 对象传递** 的模式：

```json
HTTP/1.1 200 OK
Content-Type: application/json

{
    "code": 404,
    "msg": "请求路径/api/xxx不存在",
    "success": false,
    "data": null
}
```

### 为什么选择这种模式

| 对比项 | HTTP 200 + 业务码 | HTTP 404/405 + 业务码 |
|--------|-------------------|----------------------|
| 前端判断 | 只需判断 `code` 字段 | 要判断 HTTP status + body code |
| 网关/代理 | 统一拦截 200，按 code 分发 | 4xx 可能被网关直接拦截 |
| 熔断/监控 | 业务层统一处理 | 依赖 HTTP 状态码语义 |
| 兼容性 | 好，所有客户端通用 | 部分客户端处理 4xx 会异常 |
| 业务码灵活性 | 支持细粒度业务码（如 40001、40002） | HTTP 状态码有限 |

### 适用场景

- **内部系统/管理后台** - HTTP 200 + 业务码
- **前后端分离项目** - HTTP 200 + 业务码
- **对外开放 API** - HTTP 语义 + 业务码（可选）
- **微服务间调用** - 两者皆可，看团队规范

## 统一响应结构

```json
{
    "code": 200,        // 业务状态码：2xx 表示成功
    "msg": "success",   // 提示信息
    "data": {},         // 返回数据
    "success": true,    // 是否成功（根据 code 自动计算）
    "params": {}        // 拓展字段
}
```

## 异常处理映射

| 异常类型 | 业务码 | 说明 |
|---------|--------|------|
| `Exception` | 500 | 全局兜底异常 |
| `ServiceException` | 自定义 | 业务异常 |
| `MissingServletRequestParameterException` | 400 | 缺少参数 |
| `MethodArgumentNotValidException` | 400 | 方法参数校验失败 |
| `BindException` | 400 | 参数绑定失败 |
| `ConstraintViolationException` | 400 | 请求参数校验失败 |
| `HttpRequestMethodNotSupportedException` | 405 | 请求方法不支持 |
| `NoHandlerFoundException` | 404 | 请求路径不存在 |
