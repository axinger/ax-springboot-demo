package com.github.axinger.s7.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * PLC 集群配置 — Future-Proof 版
 *
 * 与 client1 区别:
 * - 字段直写 S7 原生地址（如 %DB1.DBD0:REAL）
 * - 不需要 address-templates 模板
 * - 任意 S7 类型直接生效（TIME / STRING / LREAL / DINT ...）
 */
@Data
@ConfigurationProperties(prefix = "plc")
public class PlcProperties {

    private final Defaults defaults = new Defaults();
    private final List<Cluster> clusters = new ArrayList<>();

    // ===================== 查询 =====================

    public List<Cluster> getEnabledClusters() {
        return clusters.stream().filter(Cluster::isEnabled).collect(Collectors.toList());
    }

    public List<Device> getAllEnabledDevices() {
        return getEnabledClusters().stream()
                .flatMap(c -> c.getEnabledDevices().stream())
                .collect(Collectors.toList());
    }

    public Cluster getClusterByDbNo(int dbNo) {
        return getEnabledClusters().stream()
                .filter(c -> c.getDevices().stream()
                        .anyMatch(d -> Integer.valueOf(dbNo).equals(d.getDbNo())))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("DB不存在: " + dbNo));
    }

    public Cluster getClusterByName(String name) {
        return clusters.stream()
                .filter(c -> name.equals(c.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("集群不存在: " + name));
    }

    // ===================== 内部类 =====================

    @Data
    public static class Defaults {
        private int rack = 0;
        private int slot = 1;
        private long timeoutMs = 5000;
    }

    @Data
    public static class Cluster {
        private String name;
        private String description;
        private String ip;
        private Integer rack;
        private Integer slot;
        private Boolean enabled;
        private final List<Device> devices = new ArrayList<>();

        public boolean isEnabled() {
            return enabled == null || enabled;
        }

        public int resolveRack(int dft) {
            return rack != null ? rack : dft;
        }

        public int resolveSlot(int dft) {
            return slot != null ? slot : dft;
        }

        public List<Device> getEnabledDevices() {
            return devices.stream().filter(Device::isEnabled).collect(Collectors.toList());
        }

        public Device getDeviceByDbNo(int dbNo) {
            return devices.stream()
                    .filter(d -> Integer.valueOf(dbNo).equals(d.getDbNo()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "集群[" + name + "]中未找到DB: " + dbNo));
        }
    }

    @Data
    public static class Device {
        private Integer dbNo;
        private String alias;
        private Boolean enabled;
        private final List<Field> fields = new ArrayList<>();

        public boolean isEnabled() {
            return enabled == null || enabled;
        }
    }

    /**
     * Future-Proof 字段定义 — 直接写 S7 原生地址
     *
     * 支持的 S7 地址格式:
     *   %DB1.DBD0:REAL         → 4字节浮点
     *   %DB1.DBW0:INT          → 2字节整数
     *   %DB1.DBX144.0:BOOL     → 位
     *   %DB1.DBB0:BYTE         → 单字节
     *   %DB1.DBD0:DINT         → 双精度整数
     *   %DB1.DBB0:STRING[20]   → 字符串
     *   ... 任意 PLC4X S7 支持的类型
     */
    @Data
    public static class Field {
        private String name;
        private String address;       // S7 原生地址：%DB1.DBD0:REAL
        private String description;
        private String unit;

        public String getTag() {
            return name;
        }
    }
}
