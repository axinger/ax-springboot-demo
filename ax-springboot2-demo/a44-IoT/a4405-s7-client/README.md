# a4405-s7-client

西门子 S7 PLC 读写 Demo — 模板转译版

## 目录

- [项目概述](#项目概述)
- [S7 数据类型完整对照表](#s7-数据类型完整对照表)
- [client1 vs client2 对比](#client1-vs-client2-对比)
- [YML 配置说明](#yml-配置说明)
- [REST 接口](#rest-接口)
- [启动](#启动)

---

## 项目概述

基于 Spring Boot 2.7 + Apache PLC4X 0.12 的西门子 S7 PLC 通信客户端。

**特性：**
- YML 配置多集群（= 多 PLC / 多 TCP 连接）
- 三层嵌套：Cluster → Device(DB块) → Field(数据点位)
- 字段自动从 YML 生成 S7 地址（模板拼接）
- 支持 INT/REAL/BOOL 三种类型（可扩展）

**架构：**
```
Cluster (name/ip/rack/slot)
  └── Device (db-no/alias)
        └── Field (name/offset/type → 自动拼 S7 地址)
```

---

## S7 数据类型完整对照表

### 最常用的三种（当前已支持）

| PLC4X 类型 | 字节数 | 地址代码 | S7 地址示例 | Java 类型 | 说明 |
|-----------|--------|---------|------------|----------|------|
| **INT**   | 2      | DBW     | `%DB1.DBW0:INT`   | Integer | 有符号整数 -32768~32767 |
| **REAL**  | 4      | DBD     | `%DB1.DBD0:REAL`  | Float   | IEEE 754 单精度浮点 |
| **BOOL**  | 1 bit  | DBX     | `%DB1.DBX0.0:BOOL`| Boolean | 位（bit 地址） |

### PLC4X S7 驱动支持的全类型

| PLC4X 类型 | 字节数 | 地址代码 | S7 地址示例 | Java 类型 | 说明 |
|-----------|--------|---------|------------|----------|------|
| BOOL      | 1 bit  | DBX     | `%DB1.DBX0.0:BOOL`      | Boolean  | 位 |
| BYTE      | 1      | DBB     | `%DB1.DBB0:BYTE`        | Byte     | 无符号字节 0~255 |
| SINT      | 1      | DBB     | `%DB1.DBB0:SINT`        | Byte     | 有符号字节 -128~127 |
| UINT_B / USINT | 1 | DBB  | `%DB1.DBB0:USINT`       | Byte     | 无符号字节 |
| INT       | 2      | DBW     | `%DB1.DBW0:INT`         | Short    | 有符号整数 |
| UINT / WORD | 2   | DBW     | `%DB1.DBW0:UINT`        | Integer  | 无符号整数 0~65535 |
| DINT      | 4      | DBD     | `%DB1.DBD0:DINT`        | Integer  | 双精度有符号整数 |
| UDINT / DWORD | 4 | DBD    | `%DB1.DBD0:UDINT`       | Long     | 无符号双整数 |
| REAL      | 4      | DBD     | `%DB1.DBD0:REAL`        | Float    | 单精度浮点 |
| LREAL     | 8      | DBD     | `%DB1.DBD0:LREAL`       | Double   | 双精度浮点 |
| CHAR      | 1      | DBB     | `%DB1.DBB0:CHAR`        | Character| 单字节字符 |
| WCHAR     | 2      | DBW     | `%DB1.DBW0:WCHAR`       | Character| Unicode 字符 |
| STRING    | N+2    | DBB     | `%DB1.DBB0:STRING[20]`  | String   | 字符串（带2字节长度头） |
| WSTRING   | 2N+2   | DBB     | `%DB1.DBB0:WSTRING[20]` | String   | 宽字符串 |
| TIME      | 4      | DBD     | `%DB1.DBD0:TIME`        | Duration | 时间（DINT，毫秒） |
| LTIME     | 8      | DBD     | `%DB1.DBD0:LTIME`       | Duration | 长时间（纳秒） |
| DATE      | 2      | DBW     | `%DB1.DBW0:DATE`        | LocalDate| 日期（自1990-01-01天数） |
| TIME_OF_DAY / TOD | 4 | DBD | `%DB1.DBD0:TOD`     | LocalTime| 一天内时间（毫秒） |
| LTOD      | 8      | DBD     | `%DB1.DBD0:LTOD`        | LocalTime| 长一天内时间 |
| DATE_AND_TIME / DT | 8 | DBD | `%DB1.DBD0:DT`    | LocalDateTime | 日期时间 |
| LDT       | 12     | DBD     | `%DB1.DBD0:LDT`         | LocalDateTime | 长日期时间 |
| S5TIME    | 2      | DBW     | `%DB1.DBW0:S5TIME`      | Duration | S5 时间格式 |
| COUNTER   | 2      | DBW     | `%DB1.DBW0:COUNTER`     | Integer  | 计数器 |
| TIMER     | 2      | DBW     | `%DB1.DBW0:TIMER`       | Integer  | 定时器 |

### 位寻址格式（BOOL 专用）

直接写入 DBX 的 bit 地址：

```yaml
fields:
  - name: robotPower
    offset: "144.0"       # 字节.位 → %DB1.DBX144.0:BOOL
    type: BOOL
  - name: deviceFree
    offset: "141.6"
    type: BOOL            # → %DB1.DBX141.6:BOOL
```

---

## client1 vs client2 对比

本项目提供 **两个版本**，演示两种不同的地址配置哲学：

| 维度 | **client1** (本仓库) | **client2** (同层 `a4405-s7-client2`) |
|------|---------------------|----------------------------------------|
| 端口 | 8085 | 8086 |
| 配置方式 | `offset: "0"` + `type: REAL` → 自动拼地址 | `address: "%DB1.DBD0:REAL"` 直写原生地址 |
| 地址生成逻辑 | YML `address-templates` 模板转译 | 无转译，字段里写完整地址 |
| 支持类型 | INT/REAL/BOOL（扩展需改代码+模板） | 上表所有 PLC4X 类型 |
| 扩展是否要改代码 | **要**（改模板+代码） | **不要**（只改 YML） |
| 配置风格 | "声明式"（描述需要什么数据） | "命令式"（写 PLC 原生地址） |
| 推荐场景 | 类型单一、团队有 PLC 新手 | 类型多样、熟练工程师、贴近未来 |

### 对比示例（配置同一字段）

**client1** (`a4405-s7-client`)：
```yaml
plc:
  address-templates:
    INT:  "DBW"
    REAL: "DBD"
    BOOL: "DBX"
  clusters:
    - name: line1-main
      ip: 192.168.1.10
      devices:
        - db-no: 1
          fields:
            - name: voltage
              offset: "0"
              type: REAL     # → 自动拼出 %DB1.DBD0:REAL
            - name: deviceFree
              offset: "141.6"
              type: BOOL    # → 自动拼出 %DB1.DBX141.6:BOOL
```

**client2** (`a4405-s7-client2`)：
```yaml
plc:
  clusters:
    - name: line1-main
      ip: 192.168.1.10
      devices:
        - db-no: 1
          fields:
            - name: voltage
              address: "%DB1.DBD0:REAL"       # 直写
            - name: deviceFree
              address: "%DB1.DBX141.6:BOOL"   # 直写
            - name: weldTime
              address: "%DB1.DBW100:TIME"     # 零代码支持更多类型
```

---

## YML 配置说明

### 地址模板（address-templates）

| Key   | Value | 说明 |
|-------|-------|------|
| INT   | DBW   | 2 字节整数（WORD 寻址） |
| REAL  | DBD   | 4 字节浮点（DWORD 寻址） |
| BOOL  | DBX   | 位寻址（字节.位 格式，如 141.6） |

### 三层嵌套结构

```yaml
plc:
  defaults:                  # 全局默认（cluster/device 可覆盖）
    rack: 0
    slot: 1
    timeout-ms: 5000

  address-templates:         # 地址代码映射
    INT: "DBW"
    REAL: "DBD"
    BOOL: "DBX"

  clusters:                  # 集群列表（= PLC 列表 = TCP 连接列表）
    - name: line1-main       # 集群唯一标识
      description: 1号线主站
      ip: 192.168.1.10       # PLC IP
      rack: 0                # 机架号（可覆盖 defaults.rack）
      slot: 1                # 槽号
      enabled: true          # 开关

      devices:               # DB 块列表
        - db-no: 1           # DB 编号
          name: 机器人1
          alias: 1号机器人
          fields:            # 该 DB 的字段列表
            - name: voltage  # 变量名（亦作 tag 标识）
              offset: "0"    # 字节偏移（布尔用 "144.0"）
              type: REAL     # 类型（需匹配 address-templates）
              description: ""
              unit: V
```

---

## REST 接口

### 连接管理

| 方法 | URL | 说明 |
|------|-----|------|
| GET | `/s7/status` | 所有集群连接状态 |
| GET | `/s7/reconnect` | 重连所有集群 |
| GET | `/s7/disconnect` | 断开所有集群 |

### 读取

| 方法 | URL | 说明 |
|------|-----|------|
| GET | `/s7/read/all` | 读所有集群/DB/字段（字段映射驱动） |
| GET | `/s7/read/device?dbNo=1` | 读指定 DB 的所有字段 |
| GET | `/s7/read/field?dbNo=1&fieldName=voltage` | 读单个字段（自动定位集群） |
| GET | `/s7/read/explicit?cluster=line1-main&dbNo=1&fieldName=voltage` | 读字段（显式指定集群） |

### 写入

| 方法 | URL | 说明 |
|------|-----|------|
| GET | `/s7/write/field?dbNo=1&fieldName=robotPower&value=true` | 写字段（自动定位） |
| GET | `/s7/write/explicit?cluster=line1-main&dbNo=1&fieldName=robotPower&value=true` | 写字段（显式集群） |
| GET | `/s7/write/addr?cluster=line1-main&address=%25DB1.DBW86:INT&value=5` | 直接写地址 |

### 调试

| 方法 | URL | 说明 |
|------|-----|------|
| GET | `/s7/meta` | 查看所有字段映射 + 自动生成的 S7 地址 |

### 示例调用

```bash
# 查看连接状态
curl http://localhost:8085/s7/status

# 读 DB1 所有字段
curl http://localhost:8085/s7/read/device?dbNo=1

# 读单个字段
curl http://localhost:8085/s7/read/field?dbNo=1&fieldName=voltage

# 写单个字段
curl http://localhost:8085/s7/write/field?dbNo=1&fieldName=robotPower&value=true

# 查看 YML 字段映射 + 自动生成的地址
curl http://localhost:8085/s7/meta
```

---

## 启动

```bash
mvn clean package -DskipTests
java -jar target/a4405-s7-client-*.jar

# 或
mvn spring-boot:run
```

**启动后自动连接**所有启用的 PLC 集群（`@PostConstruct`）。

修改 IP 等配置只需改 `src/main/resources/application.yml`，重启即可。

---

## 端口与依赖

| 配置 | 值 |
|------|-----|
| HTTP 端口 | `8085` |
| PLC 协议 | S7 (`s7://ip?remote-rack=0&remote-slot=1`) |
| PLC4X 版本 | 0.12.0 |
| Spring Boot | 2.7.18 |
| Java | 21 |

---

## 常见问题

**Q: 新增一种 S7 类型（如 DINT）怎么办？**
A: 改两个地方：
1. `application.yml` 的 `address-templates` 加一行：`DINT: "DBD"`
2. `PlcProperties.Field.toAddress()` 默认逻辑已自动处理（直接拼类型名），无需改代码

**Q: 新增一个 DB 设备怎么办？**
A: 仅改 YML，无需改代码：
```yaml
devices:
  - db-no: 5              # 新增
    name: 机器人5
    fields:
      - name: voltage
        offset: "0"
        type: REAL
```

**Q: DB 编号能重复吗？**
A: 可以，但**关联数据读不出来**（`getClusterByDbNo` 只取第一个匹配的集群）。建议全局唯一。

**Q: 怎么切换 PLC 协议（比如改 Modbus）？**
A: 这是 S7 demo；换协议要换 driver。如需同时支持多种协议，建议每个协议一个模块（如 `a4405-modbus`）。
