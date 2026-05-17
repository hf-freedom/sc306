<template>
  <div class="timeout-approval">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item">
            <div class="stat-value" style="color: #409EFF;">{{ statistics.pendingTimeout || 0 }}</div>
            <div class="stat-label">等待超时的审批</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item">
            <div class="stat-value" style="color: #E6A23C;">{{ statistics.totalTimeout || 0 }}</div>
            <div class="stat-label">总超时次数</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item">
            <div class="stat-value" style="color: #67C23A;">{{ statistics.transferred || 0 }}</div>
            <div class="stat-label">自动转办次数</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item">
            <div class="stat-value" style="color: #F56C6C;">{{ statistics.escalated || 0 }}</div>
            <div class="stat-label">自动升级次数</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="box-card" style="margin-top: 20px;">
      <div slot="header" class="clearfix" style="display: flex; justify-content: space-between; align-items: center;">
        <span>等待超时的审批</span>
        <el-button size="mini" @click="loadData" :loading="loading">
          <i class="el-icon-refresh"></i> 刷新
        </el-button>
      </div>
      <el-table :data="timeoutProcesses" stripe border style="width: 100%;" v-loading="loading">
        <el-table-column prop="processName" label="流程名称" width="150"></el-table-column>
        <el-table-column prop="initiatorName" label="申请人" width="100"></el-table-column>
        <el-table-column label="申请金额" width="100">
          <template slot-scope="scope">
            ¥{{ getFormAmount(scope.row.formData) }}
          </template>
        </el-table-column>
        <el-table-column prop="currentNodeName" label="当前节点" width="130"></el-table-column>
        <el-table-column label="节点类型" width="100">
          <template slot-scope="scope">
            <el-tag size="mini" :type="getNodeTypeAlertType(scope.row.currentNodeType)">
              {{ getNodeTypeText(scope.row.currentNodeType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审批人" width="200">
          <template slot-scope="scope">
            <span
              v-for="(approver, idx) in scope.row.approverIds"
              :key="approver"
              class="approver-tag"
              :class="{ 'approved': isApproved(scope.row.approvedApproverIds, approver) }"
            >
              {{ approver }}
              <i v-if="isApproved(scope.row.approvedApproverIds, approver)" class="el-icon-check"></i>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="timeoutMinutes" label="超时时间(分)" width="110"></el-table-column>
        <el-table-column label="超时状态" width="100">
          <template slot-scope="scope">
            <el-tag size="mini" :type="scope.row.isTimeout ? 'danger' : 'warning'">
              {{ scope.row.isTimeout ? '已超时' : '等待中' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="节点状态" width="100">
          <template slot-scope="scope">
            <el-tag size="mini" :type="getStatusType(scope.row.nodeStatus)">
              {{ getStatusText(scope.row.nodeStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="超时截止时间" width="180">
          <template slot-scope="scope">
            {{ formatTime(scope.row.timeoutAt) }}
          </template>
        </el-table-column>
        <el-table-column label="剩余时间" width="120">
          <template slot-scope="scope">
            <span :class="getRemainingTimeClass(scope.row)">
              {{ getRemainingTime(scope.row.timeoutAt, scope.row.isTimeout) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="100">
          <template slot-scope="scope">
            <el-button size="mini" type="primary" @click="goToDetail(scope.row.processId)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="timeoutProcesses.length === 0 && !loading" description="暂无等待超时的审批"></el-empty>
    </el-card>

    <el-card class="box-card" style="margin-top: 20px;">
      <div slot="header" class="clearfix">
        <span>超时处理历史</span>
      </div>
      <el-timeline v-if="timeoutHistory.length > 0">
        <el-timeline-item
          v-for="(item, index) in timeoutHistory"
          :key="index"
          :timestamp="formatTime(item.handledAt)"
          :type="item.actionType === 'TRANSFERRED' ? 'success' : 'danger'"
          placement="top"
        >
          <el-card class="history-card" shadow="never">
            <div class="history-header">
              <span class="history-title">
                <i :class="item.actionType === 'TRANSFERRED' ? 'el-icon-s-promotion' : 'el-icon-top'"></i>
                {{ item.actionType === 'TRANSFERRED' ? '自动转办' : '自动升级' }}
              </span>
              <el-tag size="mini" :type="item.actionType === 'TRANSFERRED' ? 'success' : 'danger'">
                {{ item.actionType === 'TRANSFERRED' ? 'TRANSFERRED' : 'ESCALATED' }}
              </el-tag>
            </div>
            <div class="history-content">
              <p><strong>流程：</strong>{{ item.processName }} ({{ item.processId }})</p>
              <p><strong>节点：</strong>{{ item.nodeName }}</p>
              <p><strong>节点类型：</strong>{{ getNodeTypeText(item.nodeType) }}</p>
              <p><strong>审批人：</strong>{{ getApproverIdsText(item.approverIds) }}</p>
              <p><strong>处理描述：</strong>{{ item.actionDesc }}</p>
              <p class="history-time">
                <i class="el-icon-time"></i> 超时时间: {{ formatTime(item.timeoutAt) }} | 处理时间: {{ formatTime(item.handledAt) }}
              </p>
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-if="timeoutHistory.length === 0" description="暂无超时处理历史"></el-empty>
    </el-card>

    <div class="rule-explanation" style="margin-top: 20px;">
      <el-card>
        <div slot="header">
          <span>超时处理规则说明</span>
        </div>
        <el-row :gutter="20">
          <el-col :span="12">
            <div class="rule-item">
              <div class="rule-icon" style="background: #67C23A;">
                <i class="el-icon-s-promotion"></i>
              </div>
              <div class="rule-content">
                <h4>自动转办 (TRANSFERRED)</h4>
                <p>当节点配置了<strong>多个审批人</strong>时，审批超时后系统自动转交给其他审批人处理。</p>
                <p class="rule-scenario"><strong>适用场景：</strong>并行审批、会签、或签等多人审批节点</p>
              </div>
            </div>
          </el-col>
          <el-col :span="12">
            <div class="rule-item">
              <div class="rule-icon" style="background: #F56C6C;">
                <i class="el-icon-top"></i>
              </div>
              <div class="rule-content">
                <h4>自动升级 (ESCALATED)</h4>
                <p>当节点只有<strong>一个审批人</strong>时，审批超时后系统自动升级上报给上级领导处理。</p>
                <p class="rule-scenario"><strong>适用场景：</strong>串行审批单人节点</p>
              </div>
            </div>
          </el-col>
        </el-row>
        <el-alert
          title="扫描频率"
          description="系统每10秒自动扫描一次超时审批，对超时的申请自动进行转办或升级处理。"
          type="info"
          :closable="false"
          show-icon
          style="margin-top: 15px;"
        ></el-alert>
      </el-card>
    </div>
  </div>
</template>

<script>
import axios from 'axios'

export default {
  name: 'TimeoutApproval',
  data() {
    return {
      loading: false,
      statistics: {},
      timeoutProcesses: [],
      timeoutHistory: [],
      timer: null
    }
  },
  mounted() {
    this.loadData()
    this.startAutoRefresh()
  },
  beforeDestroy() {
    if (this.timer) {
      clearInterval(this.timer)
    }
  },
  methods: {
    startAutoRefresh() {
      this.timer = setInterval(() => {
        this.loadData()
      }, 10000)
    },
    loadData() {
      this.loading = true
      Promise.all([
        axios.get('/api/approval/timeout/statistics'),
        axios.get('/api/approval/timeout/processes'),
        axios.get('/api/approval/timeout/history')
      ]).then(([statsRes, processesRes, historyRes]) => {
        if (statsRes.data.success) {
          this.statistics = statsRes.data.data
        }
        if (processesRes.data.success) {
          this.timeoutProcesses = processesRes.data.data
        }
        if (historyRes.data.success) {
          this.timeoutHistory = historyRes.data.data.reverse()
        }
      }).finally(() => {
        this.loading = false
      })
    },
    goToDetail(processId) {
      this.$router.push(`/detail/${processId}`)
    },
    getFormAmount(formData) {
      if (!formData) return 0
      return formData.amount || 0
    },
    isApproved(approvedList, approver) {
      if (!approvedList) return false
      return approvedList.includes(approver)
    },
    getApproverIdsText(approverIds) {
      if (!approverIds) return '-'
      return approverIds.join(', ')
    },
    getNodeTypeText(type) {
      const map = {
        'SERIAL': '串行审批',
        'PARALLEL': '并行审批',
        'COUNTERSIGN': '会签',
        'OR_SIGN': '或签'
      }
      return map[type] || type
    },
    getNodeTypeAlertType(nodeType) {
      const types = {
        'SERIAL': 'info',
        'PARALLEL': 'primary',
        'COUNTERSIGN': 'warning',
        'OR_SIGN': 'success'
      }
      return types[nodeType] || 'info'
    },
    getStatusType(status) {
      const map = {
        'PENDING': 'warning',
        'APPROVED': 'success',
        'REJECTED': 'danger',
        'TRANSFERRED': 'success',
        'ESCALATED': 'danger',
        'COMPLETED': 'success'
      }
      return map[status] || ''
    },
    getStatusText(status) {
      const map = {
        'PENDING': '待审批',
        'APPROVED': '已通过',
        'REJECTED': '已驳回',
        'TRANSFERRED': '已转办',
        'ESCALATED': '已升级',
        'COMPLETED': '已完成'
      }
      return map[status] || status
    },
    formatTime(time) {
      if (!time) return ''
      return new Date(time).toLocaleString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit'
      })
    },
    getRemainingTime(timeoutAt, isTimeout) {
      if (!timeoutAt) return '-'
      const now = new Date().getTime()
      const timeout = new Date(timeoutAt).getTime()
      const diff = timeout - now
      
      if (diff <= 0) {
        const overdue = Math.abs(diff)
        const minutes = Math.floor(overdue / 60000)
        const seconds = Math.floor((overdue % 60000) / 1000)
        return `已超时 ${minutes}分${seconds}秒`
      }
      
      const minutes = Math.floor(diff / 60000)
      const seconds = Math.floor((diff % 60000) / 1000)
      return `${minutes}分${seconds}秒`
    },
    getRemainingTimeClass(row) {
      if (!row.timeoutAt) return ''
      const now = new Date().getTime()
      const timeout = new Date(row.timeoutAt).getTime()
      const diff = timeout - now
      
      if (diff <= 0) return 'text-danger'
      if (diff <= 60000) return 'text-warning'
      return 'text-success'
    }
  }
}
</script>

<style scoped>
.timeout-approval {
  max-width: 1400px;
  margin: 0 auto;
}
.stat-card {
  text-align: center;
}
.stat-value {
  font-size: 32px;
  font-weight: bold;
  margin-bottom: 8px;
}
.stat-label {
  color: #909399;
  font-size: 14px;
}
.approver-tag {
  display: inline-block;
  padding: 2px 8px;
  margin-right: 5px;
  background: #f4f4f5;
  border-radius: 4px;
  font-size: 12px;
}
.approver-tag.approved {
  background: #f0f9eb;
  color: #67c23a;
}
.history-card {
  border: 1px solid #ebeef5;
  margin-bottom: 10px;
}
.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.history-title {
  font-weight: bold;
  font-size: 14px;
}
.history-title i {
  margin-right: 5px;
}
.history-content p {
  margin: 4px 0;
  font-size: 13px;
  color: #606266;
}
.history-time {
  color: #909399;
  font-size: 12px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid #ebeef5;
}
.text-danger {
  color: #f56c6c;
  font-weight: bold;
}
.text-warning {
  color: #e6a23c;
  font-weight: bold;
}
.text-success {
  color: #67c23a;
}
.rule-item {
  display: flex;
  align-items: flex-start;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 8px;
}
.rule-icon {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 24px;
  margin-right: 15px;
  flex-shrink: 0;
}
.rule-content h4 {
  margin: 0 0 8px 0;
  font-size: 16px;
}
.rule-content p {
  margin: 4px 0;
  font-size: 13px;
  color: #606266;
}
.rule-scenario {
  color: #909399;
  font-size: 12px;
}
</style>
