package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.dto.WorkloadFinalWorkloadDTO;
import com.jscm.yxtyg.dto.WorkloadRequirementSaveDTO;
import com.jscm.yxtyg.entity.WorkloadRequirement;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.WorkloadRequirementMapper;
import com.jscm.yxtyg.vo.WorkloadRequirementVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 工作量核定服务测试
 */
@ExtendWith(MockitoExtension.class)
class WorkloadRequirementServiceImplTest {

    @Mock
    private WorkloadRequirementMapper workloadRequirementMapper;

    private WorkloadRequirementServiceImpl workloadRequirementService;

    @BeforeEach
    void setUp() {
        workloadRequirementService = new WorkloadRequirementServiceImpl();
        ReflectionTestUtils.setField(workloadRequirementService, "baseMapper", workloadRequirementMapper);
    }

    @Test
    void addRequirementShouldUseWaitingStatus() {
        WorkloadRequirementSaveDTO dto = new WorkloadRequirementSaveDTO();
        dto.setRequirementName("客服系统登录优化");
        dto.setProductManager("张三");
        dto.setBelongingSystem("客服系统");
        dto.setInitialWorkload(new BigDecimal("8.00"));
        dto.setInitialAmount(new BigDecimal("4000.00"));
        dto.setRemark("第一批试点需求");

        when(workloadRequirementMapper.insert(any(WorkloadRequirement.class))).thenAnswer(invocation -> {
            WorkloadRequirement entity = invocation.getArgument(0);
            entity.setId(1L);
            return 1;
        });

        WorkloadRequirementVO result = workloadRequirementService.addRequirement(dto);

        assertEquals("待填写", result.getStatus());
        assertEquals(new BigDecimal("8.00"), result.getInitialWorkload());
        assertNull(result.getFinalWorkload());
        assertNull(result.getReducedWorkload());
    }

    @Test
    void fillFinalWorkloadShouldCalculateReducedWorkloadAndUpdateStatus() {
        WorkloadRequirement entity = new WorkloadRequirement();
        entity.setId(1L);
        entity.setRequirementName("客服系统登录优化");
        entity.setProductManager("张三");
        entity.setBelongingSystem("客服系统");
        entity.setInitialWorkload(new BigDecimal("8.00"));
        entity.setStatus("待填写");

        WorkloadFinalWorkloadDTO dto = new WorkloadFinalWorkloadDTO();
        dto.setId(1L);
        dto.setFinalWorkload(new BigDecimal("6.50"));
        dto.setRemark("产品经理已确认");

        when(workloadRequirementMapper.selectById(1L)).thenReturn(entity);
        when(workloadRequirementMapper.updateById(any(WorkloadRequirement.class))).thenReturn(1);

        WorkloadRequirementVO result = workloadRequirementService.fillFinalWorkload(dto);

        assertEquals("已填写", result.getStatus());
        assertEquals(new BigDecimal("6.50"), result.getFinalWorkload());
        assertEquals(new BigDecimal("1.50"), result.getReducedWorkload());
        assertEquals("产品经理已确认", result.getRemark());
    }

    @Test
    void fillFinalWorkloadShouldAllowNegativeReducedWorkload() {
        WorkloadRequirement entity = new WorkloadRequirement();
        entity.setId(1L);
        entity.setRequirementName("客服系统登录优化");
        entity.setProductManager("张三");
        entity.setBelongingSystem("客服系统");
        entity.setInitialWorkload(new BigDecimal("5.00"));
        entity.setStatus("待填写");

        WorkloadFinalWorkloadDTO dto = new WorkloadFinalWorkloadDTO();
        dto.setId(1L);
        dto.setFinalWorkload(new BigDecimal("6.00"));

        when(workloadRequirementMapper.selectById(1L)).thenReturn(entity);
        when(workloadRequirementMapper.updateById(any(WorkloadRequirement.class))).thenReturn(1);

        WorkloadRequirementVO result = workloadRequirementService.fillFinalWorkload(dto);

        assertEquals(new BigDecimal("-1.00"), result.getReducedWorkload());
        assertEquals("已填写", result.getStatus());
    }

    @Test
    void fillFinalWorkloadShouldFailWhenRequirementMissing() {
        WorkloadFinalWorkloadDTO dto = new WorkloadFinalWorkloadDTO();
        dto.setId(999L);
        dto.setFinalWorkload(new BigDecimal("6.00"));

        when(workloadRequirementMapper.selectById(999L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> workloadRequirementService.fillFinalWorkload(dto));

        assertEquals("需求不存在", exception.getMessage());
    }
}
