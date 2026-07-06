package com.github.axinger.sim;

import com.github.axinger.sim.config.PlcServerConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * S7 PLC 模拟服务端 — 数据层
 *
 * 注意: 这是"数据模拟层"，不是真正的 S7 协议服务器。
 * 真实 S7 协议服务器需要实现复杂的 S7 通信协议 (ISO-TCP + S7COMM)。
 *
 * 用途:
 * 1. 在没有真实 PLC 时，模拟 PLC 的 DB 块内存数据
 * 2. 提供 REST API 预设/修改/读取数据
 * 3. 心跳线程模拟数据变化
 * 4. 配合真实 S7 协议服务器 (见 README) 使用
 *
 * 如需真正的 S7 协议服务器，推荐:
 * - PLC4X 自带的 Plc4xServer CLI 工具
 * - S7ProSim (商业)
 * - Snap7 Server (开源)
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class S7ServerService {

    private final PlcServerConfig config;

    /** 内存：地址 → 当前值（模拟 PLC 的 DB 存储区） */
    private final Map<String, Object> memory = new ConcurrentHashMap<>();

    /** 心跳线程 */
    private ScheduledExecutorService heartbeat;

    @PostConstruct
    public void init() {
        initDefaultData();
        startHeartbeat();
    }

    /**
     * 初始化默认数据（模拟 PLC 上电后的初始值）
     */
    private void initDefaultData() {
        // DB1 — 1号机器人
        memory.put("%DB1.DBD0:REAL", 22.5f);       // 电压
        memory.put("%DB1.DBD4:REAL", 185.3f);      // 电流
        memory.put("%DB1.DBW86:INT", 0);           // 完成焊缝
        memory.put("%DB1.DBX141.6:BOOL", true);    // 空闲
        memory.put("%DB1.DBX141.7:BOOL", true);    // 任务完成
        memory.put("%DB1.DBX144.0:BOOL", true);    // 机器人通电
        memory.put("%DB1.DBX144.1:BOOL", true);    // 焊机通电

        // DB2 — 2号机器人
        memory.put("%DB2.DBD0:REAL", 23.1f);
        memory.put("%DB2.DBD4:REAL", 190.0f);
        memory.put("%DB2.DBX144.0:BOOL", true);

        // DB3 — 3号机器人
        memory.put("%DB3.DBD0:REAL", 21.8f);
        memory.put("%DB3.DBD4:REAL", 178.5f);
        memory.put("%DB3.DBX144.0:BOOL", true);

        // DB4 — 4号机器人
        memory.put("%DB4.DBD0:REAL", 24.0f);
        memory.put("%DB4.DBD4:REAL", 195.2f);
        memory.put("%DB4.DBX144.0:BOOL", true);
        memory.put("%DB4.DBX141.7:BOOL", true);

        log.info("初始化模拟数据完成，共 {} 个地址", memory.size());
    }

    /**
     * 启动心跳 — 模拟数据变化
     */
    private void startHeartbeat() {
        heartbeat = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "plc-heartbeat");
            t.setDaemon(true);
            return t;
        });

        heartbeat.scheduleAtFixedRate(() -> {
            // 模拟电压波动
            memory.forEach((k, v) -> {
                if (k.contains("DBD0") && v instanceof Float f) {
                    // 电压 ±0.5 波动
                    float delta = (float) (Math.random() - 0.5);
                    memory.put(k, f + delta);
                }
            });

            // 计数累加
            memory.computeIfPresent("%DB1.DBW86:INT", (k, v) -> ((Integer) v + 1) % 1000);
        }, 1, 1, TimeUnit.SECONDS);

        log.info("心跳模拟已启动（电压波动 + 计数累加）");
    }

    // ========================= 数据操作接口 =========================

    /**
     * 查看内存中所有地址和值
     */
    public Map<String, Object> getMemory() {
        return new LinkedHashMap<>(memory);
    }

    /**
     * 手动设置字段值
     */
    public void setValue(String address, Object value) {
        memory.put(address, value);
        log.info("设置字段 {} = {}", address, value);
    }

    /**
     * 获取字段值
     */
    public Object getValue(String address) {
        return memory.get(address);
    }

    /**
     * 删除字段
     */
    public void removeValue(String address) {
        memory.remove(address);
    }

    /**
     * 清空内存
     */
    public void clear() {
        memory.clear();
        log.info("清空所有内存数据");
    }

    /**
     * 批量设置
     */
    public void setValues(Map<String, Object> values) {
        memory.putAll(values);
        log.info("批量设置 {} 个字段", values.size());
    }

    /**
     * 模拟写入（客户端写 PLC 时调用）
     */
    public boolean write(String address, Object value) {
        memory.put(address, value);
        log.info("模拟写入 {} = {}", address, value);
        return true;
    }

    /**
     * 模拟读取（客户端读 PLC 时调用）
     */
    public Object read(String address) {
        return memory.get(address);
    }

    public boolean isRunning() {
        return heartbeat != null && !heartbeat.isShutdown();
    }
}
