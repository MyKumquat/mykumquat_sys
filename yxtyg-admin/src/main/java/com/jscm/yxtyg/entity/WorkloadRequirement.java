package com.jscm.yxtyg.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jscm.yxtyg.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 工作量核定需求实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_workload_requirement")
public class WorkloadRequirement extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 需求名称 */
    private String requirementName;

    /** 需求描述 */
    private String requirementDesc;

    /** 产品经理 */
    private String productManager;

    /** 归属系统 */
    private String belongingSystem;

    /** 初核工作量（人天） */
    private BigDecimal initialWorkload;

    /** 初核金额（元） */
    private BigDecimal initialAmount;

    /** 最终核定工作量（人天） */
    private BigDecimal finalWorkload;

    /** 核减工作量（人天） */
    private BigDecimal reducedWorkload;

    /** 需求状态 */
    private String status;

    /** 备注 */
    private String remark;
}
