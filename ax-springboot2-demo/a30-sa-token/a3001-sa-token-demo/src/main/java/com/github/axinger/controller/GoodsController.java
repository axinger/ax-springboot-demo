package com.github.axinger.controller;

import com.axing.common.response.dto.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/goods")
@RequiredArgsConstructor
public class GoodsController {

    String name = "goods";

    @RequestMapping("/get")
    public Result<?> get() {
        Map<String, String> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "get");
        return Result.success(map);
    }

    @RequestMapping("/add")
    public Result<?> add() {
        Map<String, String> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "add");
        return Result.success(map);
    }

    @RequestMapping("/del")
    public Result<?> del() {
        Map<String, String> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "del");
        return Result.success(map);
    }

    @RequestMapping("/update")
    public Result<?> update() {
        Map<String, String> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "update");
        return Result.success(map);
    }

    /**
     * 商品报表 — 跨模块共享接口
     * 业务场景：订单组长需要看商品流转数据，但不能操作商品
     * 鉴权：拦截器 api-path-list 通过 permission orders:report 授权（万能钥匙）
     */
    @RequestMapping("/report")
    public Result<?> report() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "report");
        map.put("data", "商品销售报表：今日出库 120 件，入库 80 件，库存 350 件");
        return Result.success(map);
    }
}
