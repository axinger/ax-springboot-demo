package com.github.axinger.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

/**
 * 启动流程请求
 *
 * @author xing
 */
@Data
public class StartProcessRequest {

    /**
     * 流程定义KEY
     */
    @NotBlank(message = "流程定义KEY不能为空")
    private String processKey;

    /**
     * 业务主键
     */
    private String businessKey;

    /**
     * 业务标题
     */
    private String businessTitle;

    /**
     * 流程变量/表单数据
     */
    private Map<String, Object> formData;
}
