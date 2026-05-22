package com.jscm.yxtyg.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 工作量核定需求展示对象
 */
@Data
public class WorkloadRequirementVO {

    private Long id;
    private String requirementName;
    private String requirementDesc;
    private String productManager;
    private String belongingSystem;
    private BigDecimal initialWorkload;
    private BigDecimal initialAmount;
    private BigDecimal finalWorkload;
    private BigDecimal reducedWorkload;
    private String status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
