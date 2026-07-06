package com.github.axinger.s7.controller;

import com.github.axinger.s7.service.S7PlcService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * S7 PLC 读写测试接口 — Future-Proof 版
 */
@RestController
@RequestMapping("/s7")
@RequiredArgsConstructor
public class S7DemoController {

    private final S7PlcService plcService;

    /**
     * 连接状态
     * GET /s7/status
     */
    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of("clusters", plcService.getStatus());
    }

    /**
     * 重新连接所有集群
     * GET /s7/reconnect
     */
    @GetMapping("/reconnect")
    public Map<String, Object> reconnect() {
        int count = plcService.connectAll();
        return Map.of("connectedCount", count, "clusters", plcService.getStatus());
    }

    /**
     * 断开所有
     * GET /s7/disconnect
     */
    @GetMapping("/disconnect")
    public Map<String, Object> disconnect() {
        plcService.closeAll();
        return Map.of("status", "all closed");
    }

    /**
     * 读所有
     * GET /s7/read/all
     */
    @GetMapping("/read/all")
    public Map<String, Map<Integer, Map<String, Object>>> readAll() {
        return plcService.readAllFields();
    }

    /**
     * 读指定 DB 所有字段
     * GET /s7/read/device?dbNo=1
     */
    @GetMapping("/read/device")
    public Map<String, Object> readDevice(@RequestParam int dbNo) {
        return plcService.readDevice(dbNo);
    }

    /**
     * 读单个字段（自动定位集群）
     * GET /s7/read/field?dbNo=1&fieldName=voltage
     */
    @GetMapping("/read/field")
    public Map<String, Object> readField(@RequestParam int dbNo,
                                         @RequestParam String fieldName) {
        return Map.of("dbNo", dbNo, "field", fieldName, "value", plcService.readField(dbNo, fieldName));
    }

    /**
     * 读字段（显式指定集群）
     * GET /s7/read/explicit?cluster=line1-main&dbNo=1&fieldName=voltage
     */
    @GetMapping("/read/explicit")
    public Map<String, Object> readExplicit(@RequestParam(defaultValue = "line1-main") String cluster,
                                            @RequestParam int dbNo,
                                            @RequestParam String fieldName) {
        return Map.of("cluster", cluster, "dbNo", dbNo, "field", fieldName,
                "value", plcService.readFieldExplicit(cluster, dbNo, fieldName));
    }

    /**
     * 写入字段（自动定位集群）
     * GET /s7/write/field?dbNo=1&fieldName=voltage&value=12.5
     */
    @GetMapping("/write/field")
    public Map<String, Object> writeField(@RequestParam int dbNo,
                                          @RequestParam String fieldName,
                                          @RequestParam Object value) {
        return Map.of("dbNo", dbNo, "field", fieldName, "value", value,
                "success", plcService.writeField(dbNo, fieldName, value));
    }

    /**
     * 写入字段（显式指定集群）
     * GET /s7/write/explicit?cluster=line1-main&dbNo=1&fieldName=voltage&value=12.5
     */
    @GetMapping("/write/explicit")
    public Map<String, Object> writeExplicit(@RequestParam String cluster,
                                             @RequestParam int dbNo,
                                             @RequestParam String fieldName,
                                             @RequestParam Object value) {
        return Map.of("cluster", cluster, "dbNo", dbNo, "field", fieldName, "value", value,
                "success", plcService.writeFieldExplicit(cluster, dbNo, fieldName, value));
    }

    /**
     * 直接写地址
     * GET /s7/write/addr?cluster=line1-main&address=%25DB1.DBW86:INT&value=5
     */
    @GetMapping("/write/addr")
    public Map<String, Object> writeByAddress(@RequestParam String cluster,
                                              @RequestParam String address,
                                              @RequestParam Object value) {
        return Map.of("success", plcService.writeByAddress(cluster, address, value));
    }

    /**
     * 字段元数据（调试用）
     * GET /s7/meta
     */
    @GetMapping("/meta")
    public Map<String, Object> meta() {
        return plcService.getFieldMeta();
    }
}
