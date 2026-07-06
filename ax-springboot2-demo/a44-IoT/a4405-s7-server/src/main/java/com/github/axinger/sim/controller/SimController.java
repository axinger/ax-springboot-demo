package com.github.axinger.sim.controller;

import com.github.axinger.sim.S7ServerService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * S7 模拟服务端 REST 控制接口
 *
 * 用途:
 * - 查看/修改模拟 PLC 内存数据
 * - 测试前预设特定场景
 * - 模拟 PLC 异常（如断开、写入失败等）
 */
@RestController
@RequestMapping("/sim")
public class SimController {

    private final S7ServerService serverService;

    public SimController(S7ServerService serverService) {
        this.serverService = serverService;
    }

    /**
     * 查看所有模拟数据
     * GET /sim/memory
     */
    @GetMapping("/memory")
    public Map<String, Object> getMemory() {
        return serverService.getMemory();
    }

    /**
     * 读取单个地址
     * GET /sim/read?address=%25DB1.DBD0:REAL
     */
    @GetMapping("/read")
    public Map<String, Object> read(@RequestParam String address) {
        Object value = serverService.getValue(address);
        return Map.of("address", address, "value", value != null ? value : "NULL");
    }

    /**
     * 写入单个地址
     * POST /sim/write
     * Body: { "address": "%DB1.DBD0:REAL", "value": 25.5 }
     */
    @PostMapping("/write")
    public Map<String, Object> write(@RequestBody Map<String, Object> payload) {
        String address = (String) payload.get("address");
        Object value = payload.get("value");
        serverService.setValue(address, value);
        return Map.of("success", true, "address", address, "value", value);
    }

    /**
     * 批量写入
     * POST /sim/write/batch
     * Body: { "%DB1.DBD0:REAL": 25.5, "%DB1.DBW86:INT": 5 }
     */
    @PostMapping("/write/batch")
    public Map<String, Object> writeBatch(@RequestBody Map<String, Object> values) {
        serverService.setValues(values);
        return Map.of("success", true, "count", values.size());
    }

    /**
     * 删除地址
     * DELETE /sim/memory?address=%25DB1.DBD0:REAL
     */
    @DeleteMapping("/memory")
    public Map<String, Object> remove(@RequestParam String address) {
        serverService.removeValue(address);
        return Map.of("success", true);
    }

    /**
     * 清空所有内存
     * DELETE /sim/memory/all
     */
    @DeleteMapping("/memory/all")
    public Map<String, Object> clear() {
        serverService.clear();
        return Map.of("success", true);
    }

    /**
     * 服务状态
     * GET /sim/status
     */
    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> result = new HashMap<>();
        result.put("running", serverService.isRunning());
        result.put("addressCount", serverService.getMemory().size());
        return result;
    }

    /**
     * 模拟场景：空闲状态
     * POST /sim/scenario/idle
     */
    @PostMapping("/scenario/idle")
    public Map<String, Object> scenarioIdle() {
        serverService.setValue("%DB1.DBX141.6:BOOL", true);
        serverService.setValue("%DB1.DBX141.7:BOOL", true);
        serverService.setValue("%DB1.DBW86:INT", 0);
        return Map.of("success", true, "scenario", "空闲");
    }

    /**
     * 模拟场景：焊接工作中
     * POST /sim/scenario/working
     */
    @PostMapping("/scenario/working")
    public Map<String, Object> scenarioWorking() {
        serverService.setValue("%DB1.DBX141.6:BOOL", false);
        serverService.setValue("%DB1.DBX141.7:BOOL", false);
        serverService.setValue("%DB1.DBD0:REAL", 24.5f);
        serverService.setValue("%DB1.DBD4:REAL", 200.0f);
        return Map.of("success", true, "scenario", "焊接中");
    }

    /**
     * 模拟场景：任务完成
     * POST /sim/scenario/complete?line=5
     */
    @PostMapping("/scenario/complete")
    public Map<String, Object> scenarioComplete(@RequestParam(defaultValue = "1") int line) {
        serverService.setValue("%DB1.DBX141.6:BOOL", false);
        serverService.setValue("%DB1.DBX141.7:BOOL", true);
        serverService.setValue("%DB1.DBW86:INT", line);
        return Map.of("success", true, "scenario", "完成", "line", line);
    }
}
