<template>
  <div class="process-list">
    <el-card class="box-card">
      <div slot="header" class="clearfix" style="display: flex; justify-content: space-between; align-items: center;">
        <span>审批流程列表</span>
        <el-button type="primary" @click="$router.push('/create')">发起新申请</el-button>
      </div>
      <el-table :data="processes" stripe border style="width: 100%;">
        <el-table-column prop="processId" label="流程ID" width="250"></el-table-column>
        <el-table-column prop="processName" label="流程名称" width="150"></el-table-column>
        <el-table-column prop="initiatorName" label="申请人" width="100"></el-table-column>
        <el-table-column label="申请金额" width="100">
          <template slot-scope="scope">
            {{ scope.row.formData.amount }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template slot-scope="scope">
            <el-tag :type="getStatusType(scope.row.status)">{{ getStatusText(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180"></el-table-column>
        <el-table-column label="操作" fixed="right" width="200">
          <template slot-scope="scope">
            <el-button size="mini" type="primary" @click="viewDetail(scope.row.processId)">查看</el-button>
            <el-button size="mini" type="warning" @click="withdraw(scope.row)" v-if="scope.row.status === 'PENDING'">撤回</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script>
import axios from 'axios'

export default {
  name: 'ProcessList',
  data() {
    return {
      processes: []
    }
  },
  mounted() {
    this.loadProcesses()
  },
  methods: {
    loadProcesses() {
      axios.get('/api/approval/processes').then(response => {
        if (response.data.success) {
          this.processes = response.data.data
        }
      })
    },
    viewDetail(processId) {
      this.$router.push(`/detail/${processId}`)
    },
    withdraw(row) {
      this.$confirm('确认要撤回该申请吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        axios.post(`/api/approval/withdraw/${row.processId}/${row.initiatorId}`).then(response => {
          if (response.data.success) {
            this.$message.success('撤回成功！')
            this.loadProcesses()
          } else {
            this.$message.error(response.data.message)
          }
        })
      }).catch(() => {})
    },
    getStatusType(status) {
      const map = {
        'PENDING': 'warning',
        'APPROVED': 'success',
        'REJECTED': 'danger',
        'COMPLETED': 'success',
        'CANCELLED': 'info',
        'TRANSFERRED': '',
        'ESCALATED': 'warning'
      }
      return map[status] || ''
    },
    getStatusText(status) {
      const map = {
        'PENDING': '审批中',
        'APPROVED': '已通过',
        'REJECTED': '已拒绝',
        'COMPLETED': '已完成',
        'CANCELLED': '已撤回',
        'TRANSFERRED': '已转办',
        'ESCALATED': '已升级'
      }
      return map[status] || status
    }
  }
}
</script>

<style scoped>
.process-list {
  max-width: 1200px;
  margin: 0 auto;
}
</style>
