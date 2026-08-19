package com.github.axinger.controller;

import com.axing.common.response.dto.Result;
import com.github.axinger.dto.FlowDesignJson;
import com.github.axinger.dto.StartProcessRequest;
import com.github.axinger.service.ProcessService;
import com.github.axinger.util.SecurityUtils;
import com.github.axinger.vo.ProcessDefinitionVO;
import com.github.axinger.vo.ProcessInstanceVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 流程管理控制器
 *
 * @author xing
 */
@Slf4j
@RestController
@RequestMapping("/api/workflow")
@RequiredArgsConstructor
@Tag(name = "流程管理", description = "流程定义、部署、启动等操作")
public class ProcessController {

    private final ProcessService processService;

    /**
     * 启动流程实例
     */
    @PostMapping("/process/start")
    @Operation(summary = "启动流程实例")
    public Result<String> startProcess(@Valid @RequestBody StartProcessRequest request) {
        return processService.startProcess(request);
    }

    /**
     * 启动流程实例（简化版）
     */
    @PostMapping("/process/start-simple")
    @Operation(summary = "启动流程实例（简化版）")
    public Result<String> startProcessSimple(
            @Parameter(description = "流程定义KEY") @RequestParam String processKey,
            @Parameter(description = "业务主键") @RequestParam(required = false) String businessKey,
            @Parameter(description = "业务标题") @RequestParam(required = false) String businessTitle,
            @Parameter(description = "流程变量") @RequestBody(required = false) Map<String, Object> formData) {
        return processService.startProcess(processKey, businessKey, businessTitle, formData);
    }

    /**
     * 查询流程定义列表
     */
    @GetMapping("/definitions")
    @Operation(summary = "查询流程定义列表")
    public Result<List<ProcessDefinitionVO>> listProcessDefinitions(
            @Parameter(description = "流程分类") @RequestParam(required = false) String category) {
        return processService.listProcessDefinitions(category);
    }

    /**
     * 查询我的流程实例列表
     */
    @GetMapping("/process/my")
    @Operation(summary = "查询我的流程实例")
    public Result<?> listMyProcessInstances(
            @Parameter(description = "状态") @RequestParam(required = false) String status,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小", example = "10") @RequestParam(defaultValue = "10") int size) {
        String userId = SecurityUtils.getCurrentUserId();
        return processService.listMyProcessInstances(userId, status, page, size);
    }

    /**
     * 查询流程实例详情
     */
    @GetMapping("/process/{processInstanceId}")
    @Operation(summary = "查询流程实例详情")
    public Result<ProcessInstanceVO> getProcessInstance(
            @Parameter(description = "流程实例ID") @PathVariable String processInstanceId) {
        return processService.getProcessInstance(processInstanceId);
    }

    /**
     * 删除流程实例
     */
    @DeleteMapping("/process/{processInstanceId}")
    @Operation(summary = "删除流程实例")
    public Result<Void> deleteProcessInstance(
            @Parameter(description = "流程实例ID") @PathVariable String processInstanceId,
            @Parameter(description = "删除原因") @RequestParam(defaultValue = "用户删除") String reason) {
        return processService.deleteProcessInstance(processInstanceId, reason);
    }

    /**
     * 挂起流程定义
     */
    @PostMapping("/definition/{processDefinitionId}/suspend")
    @Operation(summary = "挂起流程定义")
    public Result<Void> suspendProcessDefinition(
            @Parameter(description = "流程定义ID") @PathVariable String processDefinitionId) {
        return processService.suspendProcessDefinition(processDefinitionId);
    }

    /**
     * 激活流程定义
     */
    @PostMapping("/definition/{processDefinitionId}/activate")
    @Operation(summary = "激活流程定义")
    public Result<Void> activateProcessDefinition(
            @Parameter(description = "流程定义ID") @PathVariable String processDefinitionId) {
        return processService.activateProcessDefinition(processDefinitionId);
    }

    /**
     * 从流程设计JSON部署流程
     */
    @PostMapping("/design/deploy")
    @Operation(summary = "从流程设计JSON部署流程")
    public Result<String> deployFromDesign(@RequestBody FlowDesignJson designJson) {
        return processService.deployFromDesign(designJson);
    }

    /**
     * 获取流程图
     */
    @GetMapping(value = "/process/{processInstanceId}/diagram",
            produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "获取流程图")
    public byte[] getProcessDiagram(
            @Parameter(description = "流程实例ID") @PathVariable String processInstanceId) {
        return processService.getProcessDiagram(processInstanceId);
    }

    /**
     * 获取流程定义XML
     */
    @GetMapping("/definition/{processDefinitionId}/xml")
    @Operation(summary = "获取流程定义XML")
    public Result<String> getProcessDefinitionXml(
            @Parameter(description = "流程定义ID") @PathVariable String processDefinitionId) {
        return processService.getProcessDefinitionXml(processDefinitionId);
    }
}
