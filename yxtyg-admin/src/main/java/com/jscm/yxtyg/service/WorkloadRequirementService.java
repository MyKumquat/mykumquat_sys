package com.jscm.yxtyg.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.WorkloadFinalWorkloadDTO;
import com.jscm.yxtyg.dto.WorkloadRequirementQueryDTO;
import com.jscm.yxtyg.dto.WorkloadRequirementSaveDTO;
import com.jscm.yxtyg.entity.WorkloadRequirement;
import com.jscm.yxtyg.vo.WorkloadRequirementVO;

/**
 * 工作量核定需求服务
 */
public interface WorkloadRequirementService extends IService<WorkloadRequirement> {

    PageResult<WorkloadRequirementVO> queryPage(WorkloadRequirementQueryDTO queryDTO);

    WorkloadRequirementVO getDetail(Long id);

    WorkloadRequirementVO addRequirement(WorkloadRequirementSaveDTO dto);

    WorkloadRequirementVO updateRequirement(WorkloadRequirementSaveDTO dto);

    WorkloadRequirementVO fillFinalWorkload(WorkloadFinalWorkloadDTO dto);

    void deleteRequirement(Long id);
}
