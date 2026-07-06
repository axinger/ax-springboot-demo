# a4405-s7-server

S7 PLC **模拟服务端** — 没有真实 PLC 时的数据模拟层 + 场景模拟器

## 定位

⚠️ **这是一个"数据模拟层"，不是真正的 S7 协议服务器**

真正的 S7 协议服务器需要实现复杂的协议栈（ISO-TCP + S7COMM + 数据编码/解码）。本服务提供：

| 服务类型 | 能做什么 | 不能做什么 |
|---------|---------|-----------|
| ✅ 数据模拟 | 内存/REST 模拟 DB 数据 | ❌ 不能直接通过 S7 协议被 client1/client2 连接 |
| ✅ 场景模拟 | 预设"空闲/焊接/完成"场景 | ❌ 不支持直接 S7 read/write |
| ✅ 心跳 | 模拟电压波动、计数累加 | ❌ 不支持真正的 PLC 编程（梯形图等） |

---

## client1 + server 联合测试方案

### 方案 1：使用 PLC4X CLI（推荐，最接近真实 PLC）

PLC4X 自带 S7 协议仿真器 `Plc4xServer`：

```bash
# 下载 PLC4X 发行版
# 从 https://plc4x.apache.org/download.html 下载 plc4x-0.12.0-bin.zip

# 启动 S7 协议仿真器（监听 102 端口）
./plc4x-server --protocol=s7 --host=localhost --port=102
```

然后 client1 的 `application.yml`：
```yaml
plc:
  clusters:
    - name: line1-main
      ip: localhost    # 连本机仿真器
      rack: 0
      slot: 1
      devices:
        - db-no: 1
          fields:
            - name: voltage
              offset: "0"
              type: REAL
```

client1 就能像连真实 PLC 一样连这个 CLI 仿真器。

---

### 方案 2：使用专用 S7 仿真器

| 工具 | 协议支持 | 特点 |
|------|---------|------|
| **S7ProSim** | S7 | 商业，功能全，支持 DB 块热加载 |
| **Snap7** (snap7-server) | S7 | 开源 C++，有 Java 绑定 |
| **PLCSIM Advanced** (Siemens) | S7 | 西门子官方，需授权 |

以 Snap7 为例：
```bash
# 启动 snap7-server（监听 102 端口）
snap7-server 127.0.0.1 102
```

client1 同样连 `localhost`。

---

### 方案 3：仅用本模拟服务端做"数据层调试"

适用场景：client1/client2 的逻辑结构测试，不测协议层本身。

```bash
# 1. 启动模拟服务端
cd a4405-s7-server
mvn spring-boot:run

# 2. 通过 REST 预设测试场景
curl -X POST http://localhost:8087/sim/scenario/working

# 3. 查看内存值（手动对比 client1 返回值）
curl http://localhost:8087/sim/memory
```

---

## 快速启动

```bash
mvn clean package -DskipTests
java -jar target/a4405-s7-server-*.jar

# 或者
mvn spring-boot:run
```

启动后访问:
- http://localhost:8087/sim/status — 状态
- http://localhost:8087/sim/memory — 全部模拟数据
- http://localhost:8087/sim/scenario/working — 设定"焊接中"场景

---

## REST API

### 读取

| 方法 | URL | 说明 |
|------|-----|------|
| GET | `/sim/status` | 服务运行状态 |
| GET | `/sim/memory` | 所有地址和值 |
| GET | `/sim/read?address=%25DB1.DBD0:REAL` | 读单个地址 |

### 写入

| 方法 | URL | 说明 |
|------|-----|------|
| POST | `/sim/write` Body: `{address, value}` | 写单个地址 |
| POST | `/sim/write/batch` Body: `{地址: 值}` | 批量写入 |
| DELETE | `/sim/memory?address=...` | 删除地址 |
| DELETE | `/sim/memory/all` | 清空内存 |

### 场景模拟

| 方法 | URL | 说明 |
|------|-----|------|
| POST | `/sim/scenario/idle` | 空闲：deviceFree=true, taskComplete=true |
| POST | `/sim/scenario/working` | 焊接中：deviceFree=false |
| POST | `/sim/scenario/complete?line=5` | 完成：taskComplete=true, completeLine=N |

---

## 默认模拟数据

| 地址 | 初始值 | 心跳变化 | 说明 |
|------|-------|---------|------|
| `%DB1.DBD0:REAL` | 22.5 | 每秒 ±0.5 浮动 | 电压 |
| `%DB1.DBD4:REAL` | 185.3 | 不变 | 电流 |
| `%DB1.DBW86:INT` | 0 | 每秒 +1（0~999 循环） | 完成焊缝 |
| `%DB1.DBX141.6:BOOL` | true | 不变 | 机器人空闲 |
| `%DB1.DBX141.7:BOOL` | true | 不变 | 任务完成 |
| `%DB1.DBX144.0:BOOL` | true | 不变 | 机器人通电 |
| `%DB1.DBX144.1:BOOL` | true | 不变 | 焊机通电 |

DB2/DB3/DB4 同结构，电压/电流初始值略有不同。

---

## 端口与依赖

| 配置 | 值 |
|------|-----|
| HTTP 端口 | `8087` |
| PLC4X 版本 | 0.12.0 |
| Spring Boot | 2.7.18 |

---

## 推荐的开发/测试流程

```
开发阶段:
  1. 用 Snap7 Server 或 PLC4X CLI 在 102 端口模拟 S7 协议
  2. client1/client2 连 localhost:102
  3. 实时调试 client 的 YML 配置 / 读取逻辑

联调阶段:
  1. 本模拟服务端做"数据对照"
  2. 在 sim 预设场景 → 观察 client 读到的值是否匹配
  3. 心跳模拟验证 client 的定时轮询频率

生产阶段:
  1. 去掉模拟器
  2. client 连真实 PLC IP
  3. 调整 YML 配置即可
```

---

## 升级为真正的 S7 协议服务器

如果想在这基础上实现真正的 S7 协议，需要：

1. 引入 Netty 实现 TCP 服务
2. 解析 ISO-TCP 连接（TPKT + ISO8073 COTP）
3. 实现 S7COMM 协议（读/写/块管理）
4. 处理 DB 编码（REAL/INT/BOOL 的字节级转换）

参考 PLC4X S7 驱动源码：
- `org.apache.plc4x.java.s7.netty` 包
- `plc4j-driver-s7` 模块

此工作量较大，建议直接用现有仿真工具。
