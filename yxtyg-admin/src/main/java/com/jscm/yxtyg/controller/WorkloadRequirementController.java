package com.jscm.yxtyg.controller;

import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.common.Result;
import com.jscm.yxtyg.dto.WorkloadFinalWorkloadDTO;
import com.jscm.yxtyg.dto.WorkloadRequirementQueryDTO;
import com.jscm.yxtyg.dto.WorkloadRequirementSaveDTO;
import com.jscm.yxtyg.service.WorkloadRequirementService;
import com.jscm.yxtyg.vo.WorkloadRequirementVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 工作量核定需求控制器
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/api/workload")
public class WorkloadRequirementController {

    @Autowired
    private WorkloadRequirementService workloadRequirementService;

    /**
     * 分页查询工作量核定需求
     */
    @GetMapping("/list")
    public Result<PageResult<WorkloadRequirementVO>> list(WorkloadRequirementQueryDTO queryDTO) {
        log.info("查询工作量核定需求列表，参数：{}", queryDTO);
        return Result.success(workloadRequirementService.queryPage(queryDTO));
    }

    /**
     * 获取工作量核定需求详情
     */
    @GetMapping("/detail/{id}")
    public Result<WorkloadRequirementVO> detail(@PathVariable Long id) {
        log.info("获取工作量核定需求详情，ID：{}", id);
        return Result.success(workloadRequirementService.getDetail(id));
    }

    /**
     * 新增工作量核定需求
     */
    @PostMapping("/add")
    public Result<WorkloadRequirementVO> add(@Valid @RequestBody WorkloadRequirementSaveDTO dto) {
        log.info("新增工作量核定需求，需求名称：{}", dto.getRequirementName());
        return Result.success(workloadRequirementService.addRequirement(dto));
    }

    /**
     * 更新工作量核定需求
     */
    @PutMapping("/update")
    public Result<WorkloadRequirementVO> update(@Valid @RequestBody WorkloadRequirementSaveDTO dto) {
        log.info("更新工作量核定需求，ID：{}", dto.getId());
        return Result.success(workloadRequirementService.updateRequirement(dto));
    }

    /**
     * 填写最终核定工作量
     */
    @PutMapping("/final-workload")
    public Result<WorkloadRequirementVO> fillFinalWorkload(@Valid @RequestBody WorkloadFinalWorkloadDTO dto) {
        log.info("填写最终核定工作量，ID：{}", dto.getId());
        return Result.success(workloadRequirementService.fillFinalWorkload(dto));
    }

    /**
     * 删除工作量核定需求
     */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("删除工作量核定需求，ID：{}", id);
        workloadRequirementService.deleteRequirement(id);
        return Result.success();
    }
}
