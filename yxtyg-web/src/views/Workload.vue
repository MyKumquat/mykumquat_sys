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
            <el-button type="text" size="small" class="danger-action" @click="handleDelete(scope.row)">删除</el-button>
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
        class="table-pagination"
      />
    </el-card>

    <el-dialog :title="formTitle" :visible.sync="formVisible" width="92%" custom-class="workload-form-dialog">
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

    <el-dialog title="填写最终核定工作量" :visible.sync="finalVisible" width="92%" custom-class="workload-final-dialog">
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

    <el-dialog title="工作量核定详情" :visible.sync="detailVisible" width="92%" custom-class="workload-detail-dialog">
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

.table-pagination {
  margin-top: 15px;
  text-align: right;
}

.danger-action {
  color: #f56c6c;
}

.unit-text {
  margin-left: 8px;
  color: #606266;
}

.negative {
  color: #f56c6c;
  font-weight: 600;
}

::v-deep .workload-form-dialog {
  max-width: 620px;
}

::v-deep .workload-final-dialog {
  max-width: 480px;
}

::v-deep .workload-detail-dialog {
  max-width: 720px;
}
</style>
