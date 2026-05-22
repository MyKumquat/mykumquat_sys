package com.jscm.yxtyg.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 最终核定工作量填写参数
 */
@Data
public class WorkloadFinalWorkloadDTO {

    @NotNull(message = "需求ID不能为空")
    private Long id;

    @NotNull(message = "最终核定工作量不能为空")
    @DecimalMin(value = "0.00", message = "最终核定工作量不能小于0")
    private BigDecimal finalWorkload;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
