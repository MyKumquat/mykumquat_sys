package com.jscm.yxtyg.dto;

import lombok.Data;

/**
 * 工作量核定分页查询参数
 */
@Data
public class WorkloadRequirementQueryDTO {

    /** 当前页 */
    private Long current = 1L;

    /** 每页数量 */
    private Long size = 10L;

    /** 需求状态 */
    private String status;

    /** 产品经理 */
    private String productManager;

    /** 归属系统 */
    private String belongingSystem;

    /** 关键词：匹配需求名称或需求描述 */
    private String keyword;
}
