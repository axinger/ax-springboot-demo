package com.github.axinger.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 客户投诉 DTO
 */
@Data
public class ComplaintDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 客户姓名
     */
    private String customerName;

    /**
     * 投诉详情
     */
    private String complaintDetails;

    /**
     * 严重程度: 一般/严重/紧急
     */
    private String severity;

    /**
     * 发起人
     */
    private String initiator;
}
