package com.github.axinger.service.impl;

import com.alibaba.fastjson2.JSON;
import com.axing.common.response.dto.PageResult;
import com.axing.common.response.dto.Result;
import com.axing.common.response.exception.ServiceException;
import com.github.axinger.converter.BpmnConverter;
import com.github.axinger.dto.FlowDesignJson;
import com.github.axinger.dto.StartProcessRequest;
import com.github.axinger.entity.ProcessDefinitionEntity;
import com.github.axinger.entity.ProcessInstanceEntity;
import com.github.axinger.identity.CompanyUserService;
import com.github.axinger.mapper.ProcessDefinitionMapper;
import com.github.axinger.mapper.ProcessInstanceMapper;
import com.github.axinger.service.ProcessService;
import com.github.axinger.util.SecurityUtils;
import com.github.axinger.vo.ProcessDefinitionVO;
import com.github.axinger.vo.ProcessInstanceVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.ProcessInstance;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 流程管理服务实现
 *
 * @author xing
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessServiceImpl implements ProcessService {

    private final RuntimeService runtimeService;
    private final RepositoryService repositoryService;
    private final ProcessInstanceMapper processInstanceMapper;
    private final ProcessDefinitionMapper processDefinitionMapper;
    private final CompanyUserService companyUserService;
    private final BpmnConverter bpmnConverter;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> startProcess(StartProcessRequest request) {
        return startProcess(request.getProcessKey(), request.getBusinessKey(),
                request.getBusinessTitle(), request.getFormData());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> startProcess(String processKey, String businessKey, String businessTitle,
                                       Map<String, Object> variables) {
        // 获取当前用户ID
        String currentUserId = SecurityUtils.getCurrentUserId();

        // 设置发起人
        if (variables == null) {
            variables = new HashMap<>();
        }
        variables.put("initiator", currentUserId);

        // 生成业务主键
        if (!StringUtils.hasText(businessKey)) {
            businessKey = SecurityUtils.generateBusinessKey();
        }

        // 启动流程实例
        ProcessInstance instance = runtimeService.startProcessInstanceByKey(
                processKey, businessKey, variables);

        log.info("流程已启动: processKey={}, businessKey={}, instanceId={}, userId={}",
                processKey, businessKey, instance.getId(), currentUserId);

        // 保存业务关联数据
        ProcessInstanceEntity entity = ProcessInstanceEntity.builder()
                .processInstanceId(instance.getId())
                .processDefinitionKey(processKey)
                .processDefinitionName(instance.getProcessDefinitionName())
                .businessKey(businessKey)
                .businessTitle(businessTitle)
                .initiatorId(currentUserId)
                .initiatorName(companyUserService.getUserName(currentUserId))
                .status("RUNNING")
                .formData(JSON.toJSONString(variables))
                .build();
        processInstanceMapper.insert(entity);

        return Result.ok(instance.getId());
    }

    @Override
    public Result<List<ProcessDefinitionVO>> listProcessDefinitions(String category) {
        List<ProcessDefinition> definitions = repositoryService.createProcessDefinitionQuery()
                .latestVersion()
                .list();

        List<ProcessDefinitionVO> voList = definitions.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return Result.ok(voList);
    }

    @Override
    public Result<PageResult<ProcessDefinitionVO>> pageProcessDefinitions(int page, int size, String category) {
        var query = repositoryService.createProcessDefinitionQuery().latestVersion();

        if (StringUtils.hasText(category)) {
            query.processDefinitionCategory(category);
        }

        long total = query.count();
        int offset = (page - 1) * size;

        List<ProcessDefinition> definitions = query.listPage(offset, size);

        List<ProcessDefinitionVO> voList = definitions.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<ProcessDefinitionVO> pageResult = new PageResult<>();
        pageResult.setData(voList);
        pageResult.setCode(200);
        pageResult.setSuccess(true);

        return Result.ok(pageResult);
    }

    @Override
    public Result<PageResult<ProcessInstanceVO>> listMyProcessInstances(String userId, String status, int page, int size) {
        var query = runtimeService.createProcessInstanceQuery()
                .startedBy(userId)
                .orderByProcessInstanceStartTime()
                .desc();

        long total = query.count();
        int offset = (page - 1) * size;

        List<ProcessInstance> instances = query.listPage(offset, size);

        List<ProcessInstanceVO> voList = instances.stream()
                .map(this::convertToInstanceVO)
                .collect(Collectors.toList());

        PageResult<ProcessInstanceVO> pageResult = new PageResult<>();
        pageResult.setData(voList);
        pageResult.setCode(200);
        pageResult.setSuccess(true);

        return Result.ok(pageResult);
    }

    @Override
    public Result<ProcessInstanceVO> getProcessInstance(String processInstanceId) {
        ProcessInstance instance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();

        if (instance == null) {
            throw new ServiceException("流程实例不存在: " + processInstanceId);
        }

        return Result.ok(convertToInstanceVO(instance));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> deleteProcessInstance(String processInstanceId, String reason) {
        runtimeService.deleteProcessInstance(processInstanceId, reason);

        // 更新业务状态
        ProcessInstanceEntity entity = processInstanceMapper.findByProcessInstanceId(processInstanceId);
        if (entity != null) {
            entity.setStatus("CANCELED");
            processInstanceMapper.updateById(entity);
        }

        log.info("流程实例已删除: {}, reason={}", processInstanceId, reason);
        return Result.ok();
    }

    @Override
    public Result<Void> suspendProcessDefinition(String processDefinitionId) {
        repositoryService.suspendProcessDefinitionById(processDefinitionId);
        log.info("流程定义已挂起: {}", processDefinitionId);
        return Result.ok();
    }

    @Override
    public Result<Void> activateProcessDefinition(String processDefinitionId) {
        repositoryService.activateProcessDefinitionById(processDefinitionId);
        log.info("流程定义已激活: {}", processDefinitionId);
        return Result.ok();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> deployFromDesign(FlowDesignJson designJson) {
        // 1. 将前端JSON转换为BPMN XML
        String bpmnXml = bpmnConverter.convertToJson(designJson);

        // 2. 部署流程
        Deployment deployment = repositoryService.createDeployment()
                .addString(designJson.getProcessKey() + ".bpmn20.xml", bpmnXml)
                .name(designJson.getProcessName())
                .category(designJson.getCategory())
                .deploy();

        log.info("流程已部署: key={}, name={}, deploymentId={}",
                designJson.getProcessKey(), designJson.getProcessName(), deployment.getId());

        // 3. 保存扩展信息
        ProcessDefinitionEntity entity = ProcessDefinitionEntity.builder()
                .processDefinitionId(deployment.getId())
                .processDefinitionKey(designJson.getProcessKey())
                .name(designJson.getProcessName())
                .description(designJson.getDescription())
                .category(designJson.getCategory())
                .designJson(JSON.toJSONString(designJson))
                .bpmnXml(bpmnXml)
                .deploymentId(deployment.getId())
                .active(1)
                .build();
        processDefinitionMapper.insert(entity);

        return Result.ok(deployment.getId());
    }

    @Override
    public byte[] getProcessDiagram(String processInstanceId) {
        // 获取流程图
        ProcessInstance instance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();

        if (instance == null) {
            throw new ServiceException("流程实例不存在");
        }

        String processDefinitionId = instance.getProcessDefinitionId();

        InputStream diagramStream = repositoryService.getProcessDiagram(processDefinitionId);
        if (diagramStream == null) {
            throw new ServiceException("流程图不存在");
        }

        try {
            return diagramStream.readAllBytes();
        } catch (Exception e) {
            throw new ServiceException("获取流程图失败: " + e.getMessage());
        }
    }

    @Override
    public Result<String> getProcessDefinitionXml(String processDefinitionId) {
        InputStream xmlStream = repositoryService.getProcessModel(processDefinitionId);
        if (xmlStream == null) {
            throw new ServiceException("流程定义XML不存在");
        }

        try {
            String xml = new String(xmlStream.readAllBytes());
            return Result.ok(xml);
        } catch (Exception e) {
            throw new ServiceException("获取流程定义XML失败: " + e.getMessage());
        }
    }

    /**
     * 转换 ProcessDefinition 为 VO
     */
    private ProcessDefinitionVO convertToVO(ProcessDefinition definition) {
        ProcessDefinitionVO vo = new ProcessDefinitionVO();
        vo.setId(definition.getId());
        vo.setKey(definition.getKey());
        vo.setName(definition.getName());
        vo.setDescription(definition.getDescription());
        vo.setVersion(definition.getVersion());
        vo.setCategory(definition.getCategory());
        vo.setDeploymentId(definition.getDeploymentId());
        vo.setActive(1);
        return vo;
    }

    /**
     * 转换 ProcessInstance 为 VO
     */
    private ProcessInstanceVO convertToInstanceVO(ProcessInstance instance) {
        ProcessInstanceVO vo = new ProcessInstanceVO();
        vo.setId(instance.getId());
        vo.setProcessDefinitionKey(instance.getProcessDefinitionKey());
        vo.setProcessDefinitionName(instance.getProcessDefinitionName());
        vo.setProcessDefinitionVersion(instance.getProcessDefinitionVersion());
        vo.setBusinessKey(instance.getBusinessKey());
        vo.setStartTime(LocalDateTime.now()); // Flowable返回Date，需要转换
        vo.setStatus("RUNNING");
        return vo;
    }
}
