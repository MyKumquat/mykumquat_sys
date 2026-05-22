package com.jscm.yxtyg.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.WorkloadFinalWorkloadDTO;
import com.jscm.yxtyg.dto.WorkloadRequirementQueryDTO;
import com.jscm.yxtyg.dto.WorkloadRequirementSaveDTO;
import com.jscm.yxtyg.entity.WorkloadRequirement;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.WorkloadRequirementMapper;
import com.jscm.yxtyg.service.WorkloadRequirementService;
import com.jscm.yxtyg.vo.WorkloadRequirementVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 工作量核定需求服务实现
 */
@Slf4j
@Service
public class WorkloadRequirementServiceImpl
        extends ServiceImpl<WorkloadRequirementMapper, WorkloadRequirement>
        implements WorkloadRequirementService {

    private static final String STATUS_WAITING = "待填写";
    private static final String STATUS_FILLED = "已填写";

    @Override
    public PageResult<WorkloadRequirementVO> queryPage(WorkloadRequirementQueryDTO queryDTO) {
        LambdaQueryWrapper<WorkloadRequirement> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getStatus())) {
            wrapper.eq(WorkloadRequirement::getStatus, queryDTO.getStatus());
        }
        if (StringUtils.hasText(queryDTO.getProductManager())) {
            wrapper.like(WorkloadRequirement::getProductManager, queryDTO.getProductManager());
        }
        if (StringUtils.hasText(queryDTO.getBelongingSystem())) {
            wrapper.like(WorkloadRequirement::getBelongingSystem, queryDTO.getBelongingSystem());
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(w -> w.like(WorkloadRequirement::getRequirementName, queryDTO.getKeyword())
                    .or()
                    .like(WorkloadRequirement::getRequirementDesc, queryDTO.getKeyword()));
        }
        wrapper.orderByDesc(WorkloadRequirement::getUpdateTime);

        Page<WorkloadRequirement> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<WorkloadRequirement> result = this.page(page, wrapper);
        List<WorkloadRequirementVO> records = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), records);
    }

    @Override
    public WorkloadRequirementVO getDetail(Long id) {
        WorkloadRequirement entity = this.getById(id);
        if (entity == null) {
            throw new BusinessException("需求不存在");
        }
        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkloadRequirementVO addRequirement(WorkloadRequirementSaveDTO dto) {
        WorkloadRequirement entity = new WorkloadRequirement();
        copySaveFields(dto, entity);
        entity.setStatus(STATUS_WAITING);
        entity.setFinalWorkload(null);
        entity.setReducedWorkload(null);
        this.save(entity);
        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkloadRequirementVO updateRequirement(WorkloadRequirementSaveDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("需求ID不能为空");
        }

        WorkloadRequirement entity = this.getById(dto.getId());
        if (entity == null) {
            throw new BusinessException("需求不存在");
        }

        copySaveFields(dto, entity);
        if (entity.getFinalWorkload() != null) {
            entity.setReducedWorkload(calculateReducedWorkload(entity.getInitialWorkload(), entity.getFinalWorkload()));
            entity.setStatus(STATUS_FILLED);
        }
        this.updateById(entity);
        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkloadRequirementVO fillFinalWorkload(WorkloadFinalWorkloadDTO dto) {
        WorkloadRequirement entity = this.getById(dto.getId());
        if (entity == null) {
            throw new BusinessException("需求不存在");
        }

        entity.setFinalWorkload(dto.getFinalWorkload());
        entity.setReducedWorkload(calculateReducedWorkload(entity.getInitialWorkload(), dto.getFinalWorkload()));
        entity.setStatus(STATUS_FILLED);
        if (StringUtils.hasText(dto.getRemark())) {
            entity.setRemark(dto.getRemark());
        }
        this.updateById(entity);
        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRequirement(Long id) {
        WorkloadRequirement entity = this.getById(id);
        if (entity == null) {
            throw new BusinessException("需求不存在");
        }
        this.removeById(id);
    }

    private void copySaveFields(WorkloadRequirementSaveDTO dto, WorkloadRequirement entity) {
        entity.setRequirementName(dto.getRequirementName());
        entity.setRequirementDesc(dto.getRequirementDesc());
        entity.setProductManager(dto.getProductManager());
        entity.setBelongingSystem(dto.getBelongingSystem());
        entity.setInitialWorkload(dto.getInitialWorkload());
        entity.setInitialAmount(dto.getInitialAmount());
        entity.setRemark(dto.getRemark());
    }

    private BigDecimal calculateReducedWorkload(BigDecimal initialWorkload, BigDecimal finalWorkload) {
        return initialWorkload.subtract(finalWorkload).setScale(2);
    }

    private WorkloadRequirementVO toVO(WorkloadRequirement entity) {
        WorkloadRequirementVO vo = new WorkloadRequirementVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
