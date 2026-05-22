package com.jscm.yxtyg.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 工作量核定新增和编辑参数
 */
@Data
public class WorkloadRequirementSaveDTO {

    /** 编辑时必填，新增时为空 */
    private Long id;

    @NotBlank(message = "需求名称不能为空")
    @Size(max = 200, message = "需求名称不能超过200个字符")
    private String requirementName;

    private String requirementDesc;

    @NotBlank(message = "产品经理不能为空")
    @Size(max = 50, message = "产品经理不能超过50个字符")
    private String productManager;

    @NotBlank(message = "归属系统不能为空")
    @Size(max = 100, message = "归属系统不能超过100个字符")
    private String belongingSystem;

    @NotNull(message = "初核工作量不能为空")
    @DecimalMin(value = "0.00", message = "初核工作量不能小于0")
    private BigDecimal initialWorkload;

    @DecimalMin(value = "0.00", message = "初核金额不能小于0")
    private BigDecimal initialAmount;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
