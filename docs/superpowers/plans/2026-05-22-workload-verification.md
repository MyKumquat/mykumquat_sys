# 需求工作量核定最小闭环 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增一个可独立验证的“工作量核定”模块，支持需求录入、最终核定工作量填写、核减工作量自动计算、列表筛选和详情查看。

**Architecture:** 后端按当前单体 Spring Boot 分层新增 `workload` 业务域，使用 MyBatis-Plus 访问新增表 `t_workload_requirement`，接口统一返回 `Result` / `PageResult`。前端按现有 Vue 2 + Options API + Element UI 模式新增独立页面，挂到“数据管理”菜单下。

**Tech Stack:** Java 8、Spring Boot 2.7.18、MyBatis-Plus 3.5.3.1、MySQL 8.x、Vue 2、Vue Router、Element UI、Axios、Docker Compose。

---

## 0. 参考资料

- Spec：`docs/superpowers/specs/2026-05-22-workload-verification-design.md`
- 业务上下文：`docs/business-context.md`
- 仓库约束：`AGENTS.md`
- 本地启动：`docs/local-dev-docker.md`

## 1. 文件结构

### 后端新增文件

- `yxtyg-admin/src/main/java/com/jscm/yxtyg/entity/WorkloadRequirement.java`：工作量核定实体。
- `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadRequirementQueryDTO.java`：分页查询参数。
- `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadRequirementSaveDTO.java`：新增/编辑参数。
- `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadFinalWorkloadDTO.java`：填写最终核定工作量参数。
- `yxtyg-admin/src/main/java/com/jscm/yxtyg/vo/WorkloadRequirementVO.java`：列表和详情返回对象。
- `yxtyg-admin/src/main/java/com/jscm/yxtyg/mapper/WorkloadRequirementMapper.java`：MyBatis-Plus Mapper。
- `yxtyg-admin/src/main/java/com/jscm/yxtyg/service/WorkloadRequirementService.java`：业务接口。
- `yxtyg-admin/src/main/java/com/jscm/yxtyg/service/impl/WorkloadRequirementServiceImpl.java`：业务实现。
- `yxtyg-admin/src/main/java/com/jscm/yxtyg/controller/WorkloadRequirementController.java`：REST 接口。
- `yxtyg-admin/src/test/java/com/jscm/yxtyg/service/impl/WorkloadRequirementServiceImplTest.java`：核减计算和状态流转测试。

### 后端修改文件

- `yxtyg-admin/src/main/resources/db/init.sql`：新增 `t_workload_requirement` 表结构。

### 前端新增文件

- `yxtyg-web/src/api/workload.js`：工作量核定接口封装。
- `yxtyg-web/src/views/Workload.vue`：工作量核定页面。

### 前端修改文件

- `yxtyg-web/src/router/index.js`：新增 `/workload` 路由。
- `yxtyg-web/src/App.vue`：在“数据管理”菜单新增“工作量核定”。

---

## Task 1: 数据库表与后端数据对象

**Files:**
- Modify: `yxtyg-admin/src/main/resources/db/init.sql`
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/entity/WorkloadRequirement.java`
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadRequirementQueryDTO.java`
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadRequirementSaveDTO.java`
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadFinalWorkloadDTO.java`
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/vo/WorkloadRequirementVO.java`

- [ ] **Step 1: 在初始化 SQL 中新增表结构**

在 `yxtyg-admin/src/main/resources/db/init.sql` 中，放在 `t_agent_config` 表之前或业务表区域末尾，新增：

```sql
-- =============================================
-- 10. 工作量核定需求表
-- =============================================
DROP TABLE IF EXISTS t_workload_requirement;
CREATE TABLE t_workload_requirement (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    requirement_name VARCHAR(200) NOT NULL COMMENT '需求名称',
    requirement_desc TEXT DEFAULT NULL COMMENT '需求描述',
    product_manager VARCHAR(50) NOT NULL COMMENT '产品经理',
    belonging_system VARCHAR(100) NOT NULL COMMENT '归属系统',
    initial_workload DECIMAL(10,2) NOT NULL COMMENT '初核工作量（人天）',
    initial_amount DECIMAL(12,2) DEFAULT NULL COMMENT '初核金额（元）',
    final_workload DECIMAL(10,2) DEFAULT NULL COMMENT '最终核定工作量（人天）',
    reduced_workload DECIMAL(10,2) DEFAULT NULL COMMENT '核减工作量（人天）',
    status VARCHAR(20) NOT NULL DEFAULT '待填写' COMMENT '需求状态',
    remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_status (status),
    KEY idx_product_manager (product_manager),
    KEY idx_belonging_system (belonging_system),
    KEY idx_update_time (update_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作量核定需求表';
```

- [ ] **Step 2: 创建实体类**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/entity/WorkloadRequirement.java`：

```java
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
```

- [ ] **Step 3: 创建查询 DTO**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadRequirementQueryDTO.java`：

```java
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
```

- [ ] **Step 4: 创建新增/编辑 DTO**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadRequirementSaveDTO.java`：

```java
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
```

- [ ] **Step 5: 创建最终核定 DTO**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadFinalWorkloadDTO.java`：

```java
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
```

- [ ] **Step 6: 创建 VO**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/vo/WorkloadRequirementVO.java`：

```java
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
```

- [ ] **Step 7: 编译验证**

Run:

```powershell
docker compose build backend
```

Expected:

```text
BUILD SUCCESS
```

- [ ] **Step 8: 提交 Task 1**

```powershell
git add yxtyg-admin/src/main/resources/db/init.sql yxtyg-admin/src/main/java/com/jscm/yxtyg/entity/WorkloadRequirement.java yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadRequirementQueryDTO.java yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadRequirementSaveDTO.java yxtyg-admin/src/main/java/com/jscm/yxtyg/dto/WorkloadFinalWorkloadDTO.java yxtyg-admin/src/main/java/com/jscm/yxtyg/vo/WorkloadRequirementVO.java
git commit -m "feat: add workload requirement model"
```

---

## Task 2: 后端业务服务与测试

**Files:**
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/mapper/WorkloadRequirementMapper.java`
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/service/WorkloadRequirementService.java`
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/service/impl/WorkloadRequirementServiceImpl.java`
- Create: `yxtyg-admin/src/test/java/com/jscm/yxtyg/service/impl/WorkloadRequirementServiceImplTest.java`

- [ ] **Step 1: 先写失败测试**

创建 `yxtyg-admin/src/test/java/com/jscm/yxtyg/service/impl/WorkloadRequirementServiceImplTest.java`：

```java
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
        assertEquals(null, result.getFinalWorkload());
        assertEquals(null, result.getReducedWorkload());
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
```

- [ ] **Step 2: 运行测试确认失败**

Run:

```powershell
docker run --rm -v ${PWD}/yxtyg-admin:/workspace -w /workspace maven:3.9-eclipse-temurin-8 mvn -Dtest=WorkloadRequirementServiceImplTest test
```

Expected:

```text
cannot find symbol
```

原因是 Mapper、Service 和实现类尚未创建。

- [ ] **Step 3: 创建 Mapper**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/mapper/WorkloadRequirementMapper.java`：

```java
package com.jscm.yxtyg.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jscm.yxtyg.entity.WorkloadRequirement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 工作量核定需求Mapper
 */
@Mapper
public interface WorkloadRequirementMapper extends BaseMapper<WorkloadRequirement> {
}
```

- [ ] **Step 4: 创建 Service 接口**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/service/WorkloadRequirementService.java`：

```java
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
```

- [ ] **Step 5: 创建 Service 实现**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/service/impl/WorkloadRequirementServiceImpl.java`：

```java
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
```

- [ ] **Step 6: 运行服务测试**

Run:

```powershell
docker run --rm -v ${PWD}/yxtyg-admin:/workspace -w /workspace maven:3.9-eclipse-temurin-8 mvn -Dtest=WorkloadRequirementServiceImplTest test
```

Expected:

```text
BUILD SUCCESS
```

- [ ] **Step 7: 提交 Task 2**

```powershell
git add yxtyg-admin/src/main/java/com/jscm/yxtyg/mapper/WorkloadRequirementMapper.java yxtyg-admin/src/main/java/com/jscm/yxtyg/service/WorkloadRequirementService.java yxtyg-admin/src/main/java/com/jscm/yxtyg/service/impl/WorkloadRequirementServiceImpl.java yxtyg-admin/src/test/java/com/jscm/yxtyg/service/impl/WorkloadRequirementServiceImplTest.java
git commit -m "feat: add workload requirement service"
```

---

## Task 3: 后端 REST 接口

**Files:**
- Create: `yxtyg-admin/src/main/java/com/jscm/yxtyg/controller/WorkloadRequirementController.java`

- [ ] **Step 1: 创建控制器**

创建 `yxtyg-admin/src/main/java/com/jscm/yxtyg/controller/WorkloadRequirementController.java`：

```java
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
```

- [ ] **Step 2: 构建后端镜像验证接口编译**

Run:

```powershell
docker compose build backend
```

Expected:

```text
BUILD SUCCESS
```

- [ ] **Step 3: 启动服务并验证空列表接口**

Run:

```powershell
docker compose up -d mysql backend
```

等待后端启动后执行：

```powershell
Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:10010/api/workload/list" -TimeoutSec 10
```

Expected:

```text
StatusCode : 200
```

响应正文包含：

```json
{"code":200}
```

- [ ] **Step 4: 提交 Task 3**

```powershell
git add yxtyg-admin/src/main/java/com/jscm/yxtyg/controller/WorkloadRequirementController.java
git commit -m "feat: expose workload requirement api"
```

---

## Task 4: 前端 API、路由和菜单

**Files:**
- Create: `yxtyg-web/src/api/workload.js`
- Modify: `yxtyg-web/src/router/index.js`
- Modify: `yxtyg-web/src/App.vue`

- [ ] **Step 1: 创建前端 API 文件**

创建 `yxtyg-web/src/api/workload.js`：

```js
import request from '@/utils/request'

// 分页查询工作量核定需求
export function getWorkloadList(params) {
  return request({
    url: '/workload/list',
    method: 'get',
    params
  })
}

// 获取工作量核定需求详情
export function getWorkloadDetail(id) {
  return request({
    url: `/workload/detail/${id}`,
    method: 'get'
  })
}

// 新增工作量核定需求
export function addWorkload(data) {
  return request({
    url: '/workload/add',
    method: 'post',
    data
  })
}

// 更新工作量核定需求
export function updateWorkload(data) {
  return request({
    url: '/workload/update',
    method: 'put',
    data
  })
}

// 填写最终核定工作量
export function fillFinalWorkload(data) {
  return request({
    url: '/workload/final-workload',
    method: 'put',
    data
  })
}

// 删除工作量核定需求
export function deleteWorkload(id) {
  return request({
    url: `/workload/delete/${id}`,
    method: 'delete'
  })
}
```

- [ ] **Step 2: 新增路由**

在 `yxtyg-web/src/router/index.js` 的 `routes` 数组中，放在 `/workorder` 路由之后新增：

```js
  {
    path: '/workload',
    name: 'Workload',
    component: () => import('../views/Workload.vue'),
    meta: { title: '工作量核定' }
  },
```

- [ ] **Step 3: 新增菜单**

在 `yxtyg-web/src/App.vue` 的“数据管理”菜单中，放在“需求提单”之后新增：

```vue
            <el-menu-item index="/workload">
              <i class="el-icon-s-check"></i>
              <span>工作量核定</span>
            </el-menu-item>
```

- [ ] **Step 4: 前端构建预检查**

此时 `Workload.vue` 还未创建，运行构建应失败，错误指向缺少页面文件。

Run:

```powershell
docker run --rm -v ${PWD}/yxtyg-web:/app -w /app node:24-bookworm-slim sh -c "npm ci && npm run build"
```

Expected:

```text
Can't resolve '../views/Workload.vue'
```

- [ ] **Step 5: 提交 Task 4**

```powershell
git add yxtyg-web/src/api/workload.js yxtyg-web/src/router/index.js yxtyg-web/src/App.vue
git commit -m "feat: add workload route and api"
```

---

## Task 5: 前端工作量核定页面

**Files:**
- Create: `yxtyg-web/src/views/Workload.vue`

- [ ] **Step 1: 创建页面组件**

创建 `yxtyg-web/src/views/Workload.vue`。页面使用 Vue 2 Options API，核心结构如下：

```vue
<template>
  <div class="page-container">
    <el-card class="page-card workload-filter-card">
      <div slot="header" class="page-card__header">
        <span class="page-card__title">查询条件</span>
      </div>
      <el-form :inline="true" :model="queryParams" size="small">
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" clearable placeholder="请选择" style="width: 110px">
            <el-option label="待填写" value="待填写" />
            <el-option label="已填写" value="已填写" />
            <el-option label="已核定" value="已核定" />
          </el-select>
        </el-form-item>
        <el-form-item label="产品经理">
          <el-input v-model="queryParams.productManager" placeholder="请输入" clearable style="width: 110px" />
        </el-form-item>
        <el-form-item label="归属系统">
          <el-input v-model="queryParams.belongingSystem" placeholder="请输入" clearable style="width: 130px" />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="queryParams.keyword" placeholder="需求名称/描述" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="handleSearch">搜索</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="page-card">
      <div slot="header" class="page-card__header">
        <span class="page-card__title">需求列表</span>
        <div class="page-card__actions">
          <el-button type="primary" size="small" icon="el-icon-plus" @click="handleAdd">新增需求</el-button>
        </div>
      </div>

      <el-table :data="tableData" border stripe size="mini" v-loading="loading">
        <el-table-column prop="requirementName" label="需求名称" min-width="180">
          <template slot-scope="scope">
            <el-link type="primary" @click="handleView(scope.row)">{{ scope.row.requirementName }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="productManager" label="产品经理" width="100" />
        <el-table-column prop="belongingSystem" label="归属系统" width="130" />
        <el-table-column prop="initialWorkload" label="初核人天" width="100">
          <template slot-scope="scope">{{ formatNumber(scope.row.initialWorkload) }}</template>
        </el-table-column>
        <el-table-column prop="finalWorkload" label="最终人天" width="100">
          <template slot-scope="scope">{{ formatNullableNumber(scope.row.finalWorkload) }}</template>
        </el-table-column>
        <el-table-column prop="reducedWorkload" label="核减人天" width="100">
          <template slot-scope="scope">
            <span :class="{ negative: Number(scope.row.reducedWorkload) < 0 }">
              {{ formatNullableNumber(scope.row.reducedWorkload) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template slot-scope="scope">
            <el-tag size="small" :type="getStatusType(scope.row.status)">{{ scope.row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" width="160" />
        <el-table-column label="操作" width="210" fixed="right">
          <template slot-scope="scope">
            <el-button type="text" size="small" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button type="text" size="small" @click="handleFill(scope.row)">填写最终核定</el-button>
            <el-button type="text" size="small" style="color: #f56c6c" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        background
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        :page-size="queryParams.size"
        :current-page="queryParams.current"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        style="margin-top: 15px; text-align: right"
      />
    </el-card>

    <el-dialog :title="formTitle" :visible.sync="formVisible" width="620px">
      <el-form ref="form" :model="form" :rules="rules" label-width="120px" size="small">
        <el-form-item label="需求名称" prop="requirementName">
          <el-input v-model="form.requirementName" placeholder="请输入需求名称" />
        </el-form-item>
        <el-form-item label="产品经理" prop="productManager">
          <el-input v-model="form.productManager" placeholder="请输入产品经理" />
        </el-form-item>
        <el-form-item label="归属系统" prop="belongingSystem">
          <el-input v-model="form.belongingSystem" placeholder="请输入归属系统" />
        </el-form-item>
        <el-form-item label="初核工作量" prop="initialWorkload">
          <el-input-number v-model="form.initialWorkload" :min="0" :precision="2" :step="0.5" style="width: 180px" />
          <span class="unit-text">人天</span>
        </el-form-item>
        <el-form-item label="初核金额" prop="initialAmount">
          <el-input-number v-model="form.initialAmount" :min="0" :precision="2" :step="100" style="width: 180px" />
          <span class="unit-text">元</span>
        </el-form-item>
        <el-form-item label="需求描述">
          <el-input v-model="form.requirementDesc" type="textarea" :rows="3" placeholder="请输入需求描述" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </span>
    </el-dialog>

    <el-dialog title="填写最终核定工作量" :visible.sync="finalVisible" width="480px">
      <el-form ref="finalForm" :model="finalForm" :rules="finalRules" label-width="140px" size="small">
        <el-form-item label="需求名称">
          <span>{{ currentRow ? currentRow.requirementName : '-' }}</span>
        </el-form-item>
        <el-form-item label="初核工作量">
          <span>{{ currentRow ? formatNumber(currentRow.initialWorkload) : '-' }} 人天</span>
        </el-form-item>
        <el-form-item label="最终核定工作量" prop="finalWorkload">
          <el-input-number v-model="finalForm.finalWorkload" :min="0" :precision="2" :step="0.5" style="width: 180px" />
          <span class="unit-text">人天</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="finalForm.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="finalVisible = false">取消</el-button>
        <el-button type="primary" @click="submitFinalWorkload">提交</el-button>
      </span>
    </el-dialog>

    <el-dialog title="工作量核定详情" :visible.sync="detailVisible" width="720px">
      <el-descriptions v-if="detailData" :column="2" border size="small">
        <el-descriptions-item label="需求名称">{{ detailData.requirementName }}</el-descriptions-item>
        <el-descriptions-item label="产品经理">{{ detailData.productManager }}</el-descriptions-item>
        <el-descriptions-item label="归属系统">{{ detailData.belongingSystem }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag size="small" :type="getStatusType(detailData.status)">{{ detailData.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="初核工作量">{{ formatNumber(detailData.initialWorkload) }} 人天</el-descriptions-item>
        <el-descriptions-item label="最终核定工作量">{{ formatNullableNumber(detailData.finalWorkload) }}</el-descriptions-item>
        <el-descriptions-item label="核减工作量">{{ formatNullableNumber(detailData.reducedWorkload) }}</el-descriptions-item>
        <el-descriptions-item label="初核金额">{{ formatNullableNumber(detailData.initialAmount) }}</el-descriptions-item>
        <el-descriptions-item label="需求描述" :span="2">{{ detailData.requirementDesc || '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detailData.remark || '-' }}</el-descriptions-item>
        <el-descriptions-item label="更新时间" :span="2">{{ detailData.updateTime || '-' }}</el-descriptions-item>
      </el-descriptions>
      <span slot="footer">
        <el-button @click="detailVisible = false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import {
  getWorkloadList,
  getWorkloadDetail,
  addWorkload,
  updateWorkload,
  fillFinalWorkload,
  deleteWorkload
} from '@/api/workload'

export default {
  name: 'Workload',
  data() {
    return {
      loading: false,
      tableData: [],
      total: 0,
      queryParams: {
        current: 1,
        size: 10,
        status: '',
        productManager: '',
        belongingSystem: '',
        keyword: ''
      },
      formVisible: false,
      formTitle: '新增需求',
      form: this.createEmptyForm(),
      rules: {
        requirementName: [{ required: true, message: '请输入需求名称', trigger: 'blur' }],
        productManager: [{ required: true, message: '请输入产品经理', trigger: 'blur' }],
        belongingSystem: [{ required: true, message: '请输入归属系统', trigger: 'blur' }],
        initialWorkload: [{ required: true, message: '请输入初核工作量', trigger: 'change' }]
      },
      finalVisible: false,
      currentRow: null,
      finalForm: {
        id: null,
        finalWorkload: null,
        remark: ''
      },
      finalRules: {
        finalWorkload: [{ required: true, message: '请输入最终核定工作量', trigger: 'change' }]
      },
      detailVisible: false,
      detailData: null
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    createEmptyForm() {
      return {
        id: null,
        requirementName: '',
        requirementDesc: '',
        productManager: '',
        belongingSystem: '',
        initialWorkload: 0,
        initialAmount: null,
        remark: ''
      }
    },
    loadData() {
      this.loading = true
      getWorkloadList(this.queryParams).then(res => {
        this.tableData = res.data.records
        this.total = res.data.total
      }).finally(() => {
        this.loading = false
      })
    },
    handleSearch() {
      this.queryParams.current = 1
      this.loadData()
    },
    handleReset() {
      this.queryParams = {
        current: 1,
        size: 10,
        status: '',
        productManager: '',
        belongingSystem: '',
        keyword: ''
      }
      this.loadData()
    },
    handleSizeChange(size) {
      this.queryParams.size = size
      this.loadData()
    },
    handleCurrentChange(current) {
      this.queryParams.current = current
      this.loadData()
    },
    handleAdd() {
      this.formTitle = '新增需求'
      this.form = this.createEmptyForm()
      this.formVisible = true
    },
    handleEdit(row) {
      this.formTitle = '编辑需求'
      this.form = {
        id: row.id,
        requirementName: row.requirementName,
        requirementDesc: row.requirementDesc,
        productManager: row.productManager,
        belongingSystem: row.belongingSystem,
        initialWorkload: Number(row.initialWorkload),
        initialAmount: row.initialAmount === null || row.initialAmount === undefined ? null : Number(row.initialAmount),
        remark: row.remark
      }
      this.formVisible = true
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const request = this.form.id ? updateWorkload(this.form) : addWorkload(this.form)
        request.then(() => {
          this.$message.success('保存成功')
          this.formVisible = false
          this.loadData()
        })
      })
    },
    handleFill(row) {
      this.currentRow = row
      this.finalForm = {
        id: row.id,
        finalWorkload: row.finalWorkload === null || row.finalWorkload === undefined ? null : Number(row.finalWorkload),
        remark: row.remark || ''
      }
      this.finalVisible = true
    },
    submitFinalWorkload() {
      this.$refs.finalForm.validate(valid => {
        if (!valid) return
        fillFinalWorkload(this.finalForm).then(() => {
          this.$message.success('最终核定工作量已提交')
          this.finalVisible = false
          this.loadData()
        })
      })
    },
    handleView(row) {
      getWorkloadDetail(row.id).then(res => {
        this.detailData = res.data
        this.detailVisible = true
      })
    },
    handleDelete(row) {
      this.$confirm('确定要删除该需求吗？', '提示', { type: 'warning' }).then(() => {
        deleteWorkload(row.id).then(() => {
          this.$message.success('删除成功')
          this.loadData()
        })
      })
    },
    getStatusType(status) {
      if (status === '待填写') return 'warning'
      if (status === '已填写') return 'success'
      if (status === '已核定') return 'info'
      return ''
    },
    formatNumber(value) {
      if (value === null || value === undefined || value === '') return '-'
      return Number(value).toFixed(2)
    },
    formatNullableNumber(value) {
      if (value === null || value === undefined || value === '') return '-'
      return Number(value).toFixed(2)
    }
  }
}
</script>

<style scoped>
.workload-filter-card .el-form-item {
  margin-bottom: 0;
}

.unit-text {
  margin-left: 8px;
  color: #606266;
}

.negative {
  color: #f56c6c;
  font-weight: 600;
}
</style>
```

- [ ] **Step 2: 前端构建验证**

Run:

```powershell
docker run --rm -v ${PWD}/yxtyg-web:/app -w /app node:24-bookworm-slim sh -c "npm ci && npm run build"
```

Expected:

```text
DONE  Build complete.
```

- [ ] **Step 3: 提交 Task 5**

```powershell
git add yxtyg-web/src/views/Workload.vue
git commit -m "feat: add workload verification page"
```

---

## Task 6: 全链路验证

**Files:**
- No source changes

- [ ] **Step 1: 重建并启动完整系统**

Run:

```powershell
docker compose down -v
docker compose up --build -d
```

Expected:

```text
Container yxtyg-mysql Healthy
Container yxtyg-backend Started
Container yxtyg-frontend Started
```

- [ ] **Step 2: 检查容器状态**

Run:

```powershell
docker compose ps
```

Expected:

```text
yxtyg-mysql      Up ... healthy
yxtyg-backend    Up
yxtyg-frontend   Up
```

- [ ] **Step 3: 验证新增接口空列表**

Run:

```powershell
Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:10010/api/workload/list" -TimeoutSec 10
```

Expected:

```text
StatusCode : 200
```

响应正文包含：

```json
"total":0
```

- [ ] **Step 4: 验证新增需求接口**

Run:

```powershell
$body = @{
  requirementName = "客服系统登录优化"
  requirementDesc = "优化登录失败提示和重试体验"
  productManager = "张三"
  belongingSystem = "客服系统"
  initialWorkload = 8.0
  initialAmount = 4000.0
  remark = "第一条闭环验证数据"
} | ConvertTo-Json

Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:10010/api/workload/add" -Method Post -ContentType "application/json" -Body $body -TimeoutSec 10
```

Expected response contains:

```json
"status":"待填写"
```

- [ ] **Step 5: 验证填写最终核定接口**

先从上一步响应中取 `id`。如果手动执行，可以先查列表：

```powershell
Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:10010/api/workload/list" -TimeoutSec 10
```

再执行：

```powershell
$body = @{
  id = 1
  finalWorkload = 6.5
  remark = "产品经理已确认"
} | ConvertTo-Json

Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:10010/api/workload/final-workload" -Method Put -ContentType "application/json" -Body $body -TimeoutSec 10
```

Expected response contains:

```json
"status":"已填写"
"finalWorkload":6.5
"reducedWorkload":1.5
```

- [ ] **Step 6: 浏览器验证页面**

Open:

```text
http://localhost:10011/#/workload
```

Verify:

- 页面标题为“工作量核定”。
- 列表显示“客服系统登录优化”。
- 状态显示“已填写”。
- 初核人天为 `8.00`。
- 最终人天为 `6.50`。
- 核减人天为 `1.50`。
- 浏览器控制台无 error。

- [ ] **Step 7: 验证筛选**

在页面状态筛选中选择“待填写”，点击“搜索”。

Expected:

- 列表不显示“客服系统登录优化”。

选择“已填写”，点击“搜索”。

Expected:

- 列表显示“客服系统登录优化”。

- [ ] **Step 8: 最终提交**

```powershell
git status --short
```

Expected:

命令无输出。

如果还有验证过程产生的非源码文件，只删除本次验证产生且不属于项目源代码的文件。确认工作区干净后，无需再次提交。

---

## 计划自审

- Spec 覆盖：新增、编辑、删除、查询、详情、填写最终核定、核减计算、筛选和端到端验证均有任务覆盖。
- 类型一致性：后端实体、DTO、VO、前端 API 和页面字段统一使用 `requirementName`、`productManager`、`belongingSystem`、`initialWorkload`、`finalWorkload`、`reducedWorkload`、`status`。
- 代码风格：后端遵循 controller/service/mapper/entity/dto/vo 分层；前端遵循 Vue 2 Options API。
- 测试策略：先写服务测试，再实现服务；接口和页面通过 Docker Compose 端到端验证。
- 范围控制：未包含登录权限、催办、Excel 导入、导出、AI 或向量能力。
