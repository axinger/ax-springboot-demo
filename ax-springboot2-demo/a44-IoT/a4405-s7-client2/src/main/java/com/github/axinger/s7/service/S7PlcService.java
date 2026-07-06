package com.github.axinger.s7.service;

import com.github.axinger.s7.config.PlcProperties;
import com.github.axinger.s7.config.PlcProperties.Cluster;
import com.github.axinger.s7.config.PlcProperties.Device;
import com.github.axinger.s7.config.PlcProperties.Field;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.plc4x.java.api.PlcConnection;
import org.apache.plc4x.java.api.PlcDriverManager;
import org.apache.plc4x.java.api.messages.PlcReadResponse;
import org.apache.plc4x.java.api.messages.PlcWriteResponse;
import org.apache.plc4x.java.api.types.PlcResponseCode;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * S7 PLC 读写服务 — Future-Proof 版
 *
 * 与 client1 区别:
 * - 直接使用字段里的 address（不依赖模板转译）
 * - 支持任意 PLC4X S7 类型 (REAL/INT/BOOL/TIME/STRING/DINT/LREAL/...)。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class S7PlcService {

    private final PlcProperties plcProperties;

    private final Map<String, PlcConnection> connections = new ConcurrentHashMap<>();
    private final Map<String, Boolean> connectStatus = new ConcurrentHashMap<>();

    // ========================= 生命周期 =========================

    @PostConstruct
    public void init() {
        connectAll();
    }

    @PreDestroy
    public void cleanup() {
        closeAll();
    }

    // ========================= 连接管理 =========================

    public int connectAll() {
        int count = 0;
        for (Cluster cluster : plcProperties.getEnabledClusters()) {
            if (connectCluster(cluster)) {
                count++;
            }
        }
        log.info("连接完成: 成功 {}/{} 个集群", count, plcProperties.getEnabledClusters().size());
        return count;
    }

    public boolean connectCluster(Cluster cluster) {
        String name = cluster.getName();
        String ip = cluster.getIp();
        if (ip == null || ip.isEmpty()) {
            log.error("集群[{}]未配置IP", name);
            return false;
        }

        PlcProperties.Defaults defaults = plcProperties.getDefaults();
        int rack = cluster.resolveRack(defaults.getRack());
        int slot = cluster.resolveSlot(defaults.getSlot());
        String url = String.format("s7://%s?remote-rack=%d&remote-slot=%d", ip, rack, slot);

        try {
            PlcConnection conn = PlcDriverManager.getDefault()
                    .getConnectionManager()
                    .getConnection(url);
            if (conn == null) {
                connectStatus.put(name, false);
                return false;
            }

            connections.put(name, conn);
            connectStatus.put(name, true);
            log.info("集群[{}]连接成功: {} (设备数={})", name, url, cluster.getEnabledDevices().size());

            // 注册 YML 中所有字段的地址
            for (Device device : cluster.getEnabledDevices()) {
                registerAddresses(conn, device);
            }
            return true;
        } catch (Exception e) {
            log.error("集群[{}]连接异常: {} → {}", name, url, e.getMessage());
            connectStatus.put(name, false);
            return false;
        }
    }

    /**
     * 调试输出: 列出该 DB 所有已注册地址
     */
    private void registerAddresses(PlcConnection conn, Device device) {
        for (Field field : device.getFields()) {
            log.info("  集群[?] DB{}: {} → {}", device.getDbNo(), field.getName(), field.getAddress());
        }
    }

    public void disconnectCluster(String name) {
        PlcConnection conn = connections.remove(name);
        if (conn != null) {
            try {
                conn.close();
            } catch (Exception e) {
                log.warn("断开集群[{}]异常: {}", name, e.getMessage());
            }
        }
        connectStatus.remove(name);
    }

    public void closeAll() {
        connections.forEach((name, conn) -> {
            try {
                conn.close();
            } catch (Exception e) {
                log.warn("关闭集群[{}]异常: {}", name, e.getMessage());
            }
        });
        connections.clear();
        connectStatus.clear();
        log.info("已关闭所有集群连接");
    }

    public Map<String, Boolean> getStatus() {
        return new LinkedHashMap<>(connectStatus);
    }

    // ========================= 读取 =========================

    /**
     * 读取所有集群/设备/字段
     * 返回: clusterName → [dbNo → [fieldName → value]]
     */
    public Map<String, Map<Integer, Map<String, Object>>> readAllFields() {
        Map<String, Map<Integer, Map<String, Object>>> result = new LinkedHashMap<>();
        long timeout = plcProperties.getDefaults().getTimeoutMs();

        for (Cluster cluster : plcProperties.getEnabledClusters()) {
            PlcConnection conn = connections.get(cluster.getName());
            if (conn == null) continue;

            Map<Integer, Map<String, Object>> clusterData = new LinkedHashMap<>();
            for (Device device : cluster.getEnabledDevices()) {
                clusterData.put(device.getDbNo(), readDeviceFields(conn, device, timeout));
            }
            result.put(cluster.getName(), clusterData);
        }
        return result;
    }

    private Map<String, Object> readDeviceFields(PlcConnection conn, Device device, long timeout) {
        Map<String, Object> values = new LinkedHashMap<>();
        if (device.getFields().isEmpty()) {
            return values;
        }

        try {
            var builder = conn.readRequestBuilder();
            for (Field field : device.getFields()) {
                builder.addTagAddress(field.getTag(), field.getAddress());
            }

            PlcReadResponse response = builder.build().execute().get(timeout, TimeUnit.MILLISECONDS);

            for (Field field : device.getFields()) {
                String tag = field.getTag();
                values.put(field.getName(),
                        response.getResponseCode(tag) == PlcResponseCode.OK
                                ? response.getObject(tag) : null);
            }
        } catch (Exception e) {
            log.error("读取DB{}异常: {}", device.getDbNo(), e.getMessage());
        }
        return values;
    }

    /**
     * 读取单个 DB 的所有字段
     */
    public Map<String, Object> readDevice(int dbNo) {
        Cluster cluster = plcProperties.getClusterByDbNo(dbNo);
        PlcConnection conn = connections.get(cluster.getName());
        if (conn == null) {
            throw new IllegalStateException("集群[" + cluster.getName() + "]未连接");
        }
        Device device = cluster.getDeviceByDbNo(dbNo);
        return readDeviceFields(conn, device, plcProperties.getDefaults().getTimeoutMs());
    }

    /**
     * 读取单个字段（自动定位集群）
     */
    public Object readField(int dbNo, String fieldName) {
        return readDevice(dbNo).get(fieldName);
    }

    /**
     * 按集群名 + DB 读取单个字段（显式指定）
     */
    public Object readFieldExplicit(String clusterName, int dbNo, String fieldName) {
        PlcConnection conn = connections.get(clusterName);
        if (conn == null) {
            throw new IllegalStateException("集群[" + clusterName + "]未连接");
        }
        Cluster cluster = plcProperties.getClusterByName(clusterName);
        Device device = cluster.getDeviceByDbNo(dbNo);

        Field field = device.getFields().stream()
                .filter(f -> f.getName().equals(fieldName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("字段不存在: " + fieldName));

        long timeout = plcProperties.getDefaults().getTimeoutMs();
        try {
            PlcReadResponse response = conn.readRequestBuilder()
                    .addTagAddress(field.getTag(), field.getAddress())
                    .build()
                    .execute()
                    .get(timeout, TimeUnit.MILLISECONDS);
            return response.getResponseCode(field.getTag()) == PlcResponseCode.OK
                    ? response.getObject(field.getTag()) : null;
        } catch (Exception e) {
            log.error("读取集群[{}] DB{}.{} 异常: {}", clusterName, dbNo, fieldName, e.getMessage());
            return null;
        }
    }

    // ========================= 写入 =========================

    /**
     * 写入单个字段（自动定位集群）
     */
    public boolean writeField(int dbNo, String fieldName, Object value) {
        Cluster cluster = plcProperties.getClusterByDbNo(dbNo);
        return writeFieldExplicit(cluster.getName(), dbNo, fieldName, value);
    }

    /**
     * 写入单个字段（显式指定集群）
     */
    public boolean writeFieldExplicit(String clusterName, int dbNo, String fieldName, Object value) {
        PlcConnection conn = connections.get(clusterName);
        if (conn == null) {
            throw new IllegalStateException("集群[" + clusterName + "]未连接");
        }

        Cluster cluster = plcProperties.getClusterByName(clusterName);
        Device device = cluster.getDeviceByDbNo(dbNo);
        Field field = device.getFields().stream()
                .filter(f -> f.getName().equals(fieldName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("字段不存在: " + fieldName));

        long timeout = plcProperties.getDefaults().getTimeoutMs();
        try {
            PlcWriteResponse response = conn.writeRequestBuilder()
                    .addTagAddress(field.getTag(), field.getAddress(), value)
                    .build()
                    .execute()
                    .get(timeout, TimeUnit.MILLISECONDS);

            boolean ok = response.getResponseCode(field.getTag()) == PlcResponseCode.OK;
            log.info("写入集群[{}] DB{}.{} = {} → {}", clusterName, dbNo, fieldName, value, ok ? "成功" : "失败");
            return ok;
        } catch (Exception e) {
            log.error("写入集群[{}] DB{}.{} 异常: {}", clusterName, dbNo, fieldName, e.getMessage());
            return false;
        }
    }

    /**
     * 直接写入地址（低级接口）
     */
    public boolean writeByAddress(String clusterName, String address, Object value) {
        PlcConnection conn = connections.get(clusterName);
        if (conn == null) {
            throw new IllegalStateException("集群[" + clusterName + "]未连接");
        }

        long timeout = plcProperties.getDefaults().getTimeoutMs();
        try {
            PlcWriteResponse response = conn.writeRequestBuilder()
                    .addTagAddress("tag", address, value)
                    .build()
                    .execute()
                    .get(timeout, TimeUnit.MILLISECONDS);
            return response.getResponseCode("tag") == PlcResponseCode.OK;
        } catch (Exception e) {
            log.error("写入地址 {} 异常: {}", address, e.getMessage());
            return false;
        }
    }

    // ========================= 元数据 =========================

    /**
     * YML 中所有字段的元数据（调试用）
     */
    public Map<String, Object> getFieldMeta() {
        Map<String, Object> meta = new LinkedHashMap<>();
        for (Cluster cluster : plcProperties.getEnabledClusters()) {
            Map<String, Object> clusterMeta = new LinkedHashMap<>();
            for (Device device : cluster.getDevices()) {
                Map<String, Object> deviceMeta = new LinkedHashMap<>();
                deviceMeta.put("dbNo", device.getDbNo());
                deviceMeta.put("alias", device.getAlias());

                Map<String, Object> fieldsMeta = new LinkedHashMap<>();
                for (Field f : device.getFields()) {
                    Map<String, Object> fm = new LinkedHashMap<>();
                    fm.put("name", f.getName());
                    fm.put("address", f.getAddress());
                    fm.put("description", f.getDescription());
                    fm.put("unit", f.getUnit());
                    fieldsMeta.put(f.getName(), fm);
                }
                deviceMeta.put("fields", fieldsMeta);
                clusterMeta.put("DB" + device.getDbNo(), deviceMeta);
            }
            meta.put(cluster.getName(), clusterMeta);
        }
        return meta;
    }
}
