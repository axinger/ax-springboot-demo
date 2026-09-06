package com.github.axinger.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 报销申请 DTO
 */
@Data
public class ExpenseApplyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 申请人
     */
    private String applicant;

    /**
     * 报销金额
     */
    private BigDecimal amount;

    /**
     * 报销标题
     */
    private String title;

    /**
     * 报销描述
     */
    private String description;

    /**
     * 部门级别: 核心/普通
     */
    private String deptLevel;

    /**
     * 费用类型: 日常/差旅/招待
     */
    private String expenseType;
}
