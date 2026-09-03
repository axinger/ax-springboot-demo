# patches/ — 热更新补丁源文件

本目录包含 `DynamicCodeService` 的热更新补丁源文件。每个文件都是一个完整的类定义，
使用 Arthas 的 `mc`（内存编译）+ `redefine`/`retransform` 命令加载到运行中的 JVM。

## 文件清单

| 文件 | 修改内容 | 验证端点 |
|-----|---------|---------|
| `GreetPatch.java` | greet 添加时间戳和日志 | `GET /dynamic/greet?name=Arthas` |
| `CalculatePatch.java` | calculate 修复 Bug（加法→乘法） | `GET /dynamic/calculate?a=6&b=7` |
| `DiscountPatch.java` | calculateDiscount 添加 8 折 | `GET /dynamic/discount?price=100` |
| `TransformPatch.java` | transform 添加空值检查 | `GET /dynamic/transform` |
| `AllInOnePatch.java` | 一次性修改所有方法 | `GET /dynamic/all` |

## 使用步骤

### 方式一：redefine（直接替换，不可自动恢复）

```bash
# 1. 将补丁文件复制到服务器
# 例如: patches/GreetPatch.java → /tmp/GreetPatch.java

# 2. 连接 Arthas
java -jar arthas-boot.jar

# 3. 内存编译（生成 .class 文件到 /tmp/com/github/axinger/service/）
mc -d /tmp /tmp/GreetPatch.java

# 4. 加载新字节码（替换类定义）
redefine /tmp/com/github/axinger/service/DynamicCodeService.class

# 5. 验证：调用端点观察变化
# curl http://localhost:8080/dynamic/greet?name=Arthas
```

### 方式二：retransform（通过 Instrumentation，可恢复）

```bash
# 1. 编译补丁
mc -d /tmp /tmp/GreetPatch.java

# 2. 查看目标类的 classloader hash
sc -d com.github.axinger.service.DynamicCodeService

# 3. 使用 retransform 加载（-c 指定 classloader hash）
retransform -c 3d4e5f6d /tmp/com/github/axinger/service/DynamicCodeService.class

# 4. 查看 retransform 记录
retransform -l

# 5. 恢复原始类
retransform --delete <retransform-key>
# 或恢复所有
retransform --reset
```

### 方式三：jad → 修改 → mc → redefine（推荐）

这是最灵活的方式，直接从线上获取源码，修改后编译加载：

```bash
# 1. 反编译获取当前源码
jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java

# 2. 修改源码
vim /tmp/DynamicCodeService.java

# 3. 编译
mc -d /tmp /tmp/DynamicCodeService.java

# 4. 加载
redefine /tmp/com/github/axinger/service/DynamicCodeService.class
```

## 注意事项

1. **redefine 限制**：不能修改类名、不能增减方法/字段（只能修改方法体）、不能改变继承关系
2. **retransform 限制**：同样不能改变类结构，但可以叠加多次修改
3. **Spring Bean**：热更新后 Spring 容器中的 Bean 无需重新注入，因为对象引用不变
4. **静态字段**：可以修改静态字段的值
5. **新增方法**：如需新增方法，需使用 `retransform` 配合 `Transformer`，或使用字节码工具（如 Javassist）
