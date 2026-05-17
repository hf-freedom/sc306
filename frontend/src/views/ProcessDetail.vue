<template>
  <div class="process-detail">
    <el-card class="box-card" v-loading="loading">
      <div slot="header" class="clearfix" style="display: flex; justify-content: space-between; align-items: center;">
        <span>审批详情</span>
        <div>
          <el-button size="mini" @click="$router.push('/')">返回列表</el-button>
          <el-button size="mini" type="warning" @click="showEditForm = true" v-if="canEditForm">修改表单</el-button>
        </div>
      </div>

      <el-descriptions :column="2" border v-if="process">
        <el-descriptions-item label="流程ID">{{ process.processId }}</el-descriptions-item>
        <el-descriptions-item label="流程名称">{{ process.processName }}</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ process.initiatorName }} ({{ process.initiatorId }})</el-descriptions-item>
        <el-descriptions-item label="申请金额">¥{{ process.formData.amount }}</el-descriptions-item>
        <el-descriptions-item label="申请事由" :span="2">{{ process.formData.reason || '无' }}</el-descriptions-item>
        <el-descriptions-item label="驳回策略">
          <el-tag :type="getRejectStrategyType(process.rejectStrategy)">
            {{ getRejectStrategyText(process.rejectStrategy) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="流程状态">
          <el-tag :type="getStatusType(process.status)" size="medium">{{ getStatusText(process.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="当前节点" v-if="process.status === 'PENDING'">
          <span style="color: #409EFF; font-weight: bold;">
            {{ getCurrentNodeName() }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="完成时间" v-if="process.completedAt">
          {{ process.completedAt }}
        </el-descriptions-item>
      </el-descriptions>

      <div style="margin-top: 20px;" v-if="rejectInfo.show">
        <el-alert
          :title="rejectInfo.title"
          :type="rejectInfo.type"
          :closable="false"
          show-icon
        >
          <template slot="default">
            <p>{{ rejectInfo.description }}</p>
            <p v-if="rejectInfo.action" style="margin-top: 8px;">
              <strong>下一步操作：</strong>{{ rejectInfo.action }}
            </p>
          </template>
        </el-alert>
      </div>

      <div style="margin-top: 20px;">
        <h3 style="display: flex; align-items: center; justify-content: space-between;">
          <span>审批节点流程</span>
          <el-tag size="small">共 {{ getNodeCount() }} 个节点</el-tag>
        </h3>
        <div class="flow-nodes" v-if="process && process.nodes">
          <div
            v-for="(node, index) in process.nodes"
            :key="node.nodeId"
            class="flow-node-wrapper"
          >
            <div
              class="flow-node"
              :class="{
                'node-pending': node.status === 'PENDING' && process.currentNodeIndex === index,
                'node-approved': node.status === 'APPROVED',
                'node-rejected': node.status === 'REJECTED',
                'node-current': process.currentNodeIndex === index && process.status === 'PENDING'
              }"
            >
              <div class="node-icon">
                <i :class="getNodeIcon(node)"></i>
              </div>
              <div class="node-content">
                <div class="node-title">{{ node.nodeName }}</div>
                <div class="node-type">
                  <el-tag size="mini" :type="getNodeTypeAlertType(node.nodeType)">
                    {{ getNodeTypeText(node.nodeType) }}
                  </el-tag>
                </div>
                <div class="node-approvers">
                  <span class="label">审批人:</span>
                  <span
                    v-for="(approver, idx) in node.approverIds"
                    :key="approver"
                    class="approver-tag"
                    :class="{ 'approved': node.approvedApproverIds.includes(approver) }"
                  >
                    {{ approver }}
                    <i v-if="node.approvedApproverIds.includes(approver)" class="el-icon-check"></i>
                  </span>
                </div>
                <div class="node-status">
                  <el-tag size="mini" :type="getStatusType(node.status)">
                    {{ getStatusText(node.status) }}
                  </el-tag>
                </div>
                <div class="node-timeout" v-if="node.timeoutMinutes">
                  <i class="el-icon-time"></i> 超时: {{ node.timeoutMinutes }}分钟
                </div>
                <div class="node-withdraw" v-if="!node.allowWithdraw">
                  <el-tag size="mini" type="danger">不允许撤回</el-tag>
                </div>
              </div>
            </div>
            <div class="node-connector" v-if="index < process.nodes.length - 1">
              <i class="el-icon-arrow-down"></i>
            </div>
          </div>
        </div>
      </div>

      <div style="margin-top: 20px;" v-if="showApprovalActions">
        <el-card class="action-card">
          <div slot="header">
            <span>审批操作</span>
            <el-tag type="warning" size="mini">当前节点: {{ getCurrentNodeName() }}</el-tag>
          </div>
          <el-alert
            title="驳回规则说明"
            :description="getRejectRuleDescription()"
            type="info"
            :closable="false"
            show-icon
            style="margin-bottom: 15px;"
          ></el-alert>
          <el-form :model="approvalForm" label-width="100px">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="审批人ID">
                  <el-select v-model="approvalForm.approverId" filterable placeholder="请选择审批人">
                    <el-option
                      v-for="user in availableApprovers"
                      :key="user.userId"
                      :label="`${user.userName} (${user.userId})`"
                      :value="user.userId"
                    ></el-option>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="审批人姓名">
                  <el-input v-model="approvalForm.approverName" placeholder="请输入审批人姓名"></el-input>
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="审批意见">
              <el-input
                type="textarea"
                v-model="approvalForm.comment"
                :rows="3"
                placeholder="请输入审批意见（必填）"
              ></el-input>
            </el-form-item>
            <el-form-item>
              <el-button type="success" size="large" @click="approve">
                <i class="el-icon-check"></i> 同意
              </el-button>
              <el-button type="danger" size="large" @click="showRejectDialog = true">
                <i class="el-icon-close"></i> 驳回
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>

      <div style="margin-top: 20px;">
        <h3>审批轨迹</h3>
        <el-timeline v-if="trajectories.length > 0">
          <el-timeline-item
            v-for="trajectory in trajectories"
            :key="trajectory.trajectoryId"
            :timestamp="formatTime(trajectory.actionTime)"
            :type="getStatusType(trajectory.action)"
            placement="top"
          >
            <el-card class="trajectory-card" shadow="never">
              <div class="trajectory-header">
                <span class="trajectory-user">
                  <i class="el-icon-user"></i> {{ trajectory.approverName }}
                  <span class="trajectory-user-id">({{ trajectory.approverId }})</span>
                </span>
                <el-tag size="mini" :type="getStatusType(trajectory.action)">
                  {{ getStatusText(trajectory.action) }}
                </el-tag>
              </div>
              <div class="trajectory-node" v-if="trajectory.nodeName">
                <i class="el-icon-location-outline"></i> 节点: {{ trajectory.nodeName }}
              </div>
              <div class="trajectory-comment">
                {{ trajectory.comment }}
              </div>
            </el-card>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无审批轨迹"></el-empty>
      </div>
    </el-card>

    <el-dialog
      title="确认驳回"
      :visible.sync="showRejectDialog"
      width="500px"
      @close="showRejectDialog = false"
    >
      <el-alert
        :title="getRejectWarningTitle()"
        :description="getRejectWarningDesc()"
        type="warning"
        :closable="false"
        show-icon
      ></el-alert>
      <div style="margin-top: 20px;">
        <p><strong>驳回将产生以下影响：</strong></p>
        <ul style="margin-left: 20px; margin-top: 10px; color: #606266;">
          <li>当前节点状态将标记为"已驳回"</li>
          <li v-if="process.rejectStrategy === 'TO_START'">流程直接结束，申请被拒绝</li>
          <li v-else-if="process.rejectStrategy === 'TO_PREVIOUS'">流程回退到上一节点，重新审批</li>
          <li>后续已通过的节点将被重置</li>
        </ul>
      </div>
      <div slot="footer">
        <el-button @click="showRejectDialog = false">取消</el-button>
        <el-button type="danger" @click="confirmReject">确认驳回</el-button>
      </div>
    </el-dialog>

    <el-dialog title="修改表单" :visible.sync="showEditForm" width="600px">
      <el-alert
        title="修改表单后将重新计算审批节点"
        description="修改表单数据后，系统会根据新的金额重新生成审批流程，所有已审批的节点将被重置。"
        type="warning"
        :closable="false"
        show-icon
        style="margin-bottom: 20px;"
      ></el-alert>
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="申请金额">
          <el-input-number v-model="editForm.amount" :min="0" :step="100" style="width: 100%;"></el-input-number>
        </el-form-item>
        <el-form-item label="申请事由">
          <el-input type="textarea" v-model="editForm.reason" :rows="3"></el-input>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="showEditForm = false">取消</el-button>
        <el-button type="primary" @click="updateForm">确认修改</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios'

export default {
  name: 'ProcessDetail',
  data() {
    return {
      loading: false,
      process: null,
      trajectories: [],
      showEditForm: false,
      showRejectDialog: false,
      editForm: {
        amount: 0,
        reason: ''
      },
      approvalForm: {
        approverId: 'manager1',
        approverName: '张经理',
        comment: ''
      },
      availableApprovers: [
        { userId: 'manager1', userName: '张经理' },
        { userId: 'manager2', userName: '李经理' },
        { userId: 'finance1', userName: '王会计' },
        { userId: 'finance2', userName: '赵出纳' },
        { userId: 'finance3', userName: '孙财务总监' },
        { userId: 'ceo1', userName: '刘总' },
        { userId: 'ceo2', userName: '陈总' }
      ]
    }
  },
  computed: {
    currentStepIndex() {
      if (!this.process) return 0
      return this.process.currentNodeIndex
    },
    canEditForm() {
      return this.process && this.process.status === 'PENDING'
    },
    showApprovalActions() {
      return this.process && this.process.status === 'PENDING'
    },
    rejectInfo() {
      if (!this.process) return { show: false }
      
      if (this.process.status === 'REJECTED') {
        const rejectTrajectory = this.trajectories.find(t => t.action === 'REJECTED')
        return {
          show: true,
          title: '申请已被驳回',
          type: 'error',
          description: rejectTrajectory 
            ? `${rejectTrajectory.approverName} 驳回了申请，原因：${rejectTrajectory.comment}`
            : '申请已被驳回',
          action: '流程已结束，如需重新申请请发起新流程'
        }
      }
      
      if (this.process.status === 'PENDING' && this.process.currentNodeIndex >= 0) {
        const currentNode = this.process.nodes[this.process.currentNodeIndex]
        const rejectTrajectories = this.trajectories.filter(t => t.action === 'REJECTED')
        if (rejectTrajectories.length > 0) {
          const lastReject = rejectTrajectories[rejectTrajectories.length - 1]
          return {
            show: true,
            title: '流程已回退',
            type: 'warning',
            description: `${lastReject.approverName} 驳回了申请，已回退到「${currentNode.nodeName}」节点重新审批`,
            action: `请 ${currentNode.approverIds.join('、')} 进行审批`
          }
        }
      }
      
      return { show: false }
    }
  },
  watch: {
    'approvalForm.approverId'(newVal) {
      const user = this.availableApprovers.find(u => u.userId === newVal)
      if (user) {
        this.approvalForm.approverName = user.userName
      }
    }
  },
  mounted() {
    this.loadDetail()
  },
  methods: {
    loadDetail() {
      const processId = this.$route.params.processId
      this.loading = true
      axios.get(`/api/approval/process/${processId}`).then(response => {
        if (response.data.success) {
          this.process = response.data.data
          this.editForm.amount = this.process.formData.amount
          this.editForm.reason = this.process.formData.reason
          this.setDefaultApprover()
        }
      }).finally(() => {
        this.loading = false
      })
      this.loadTrajectories()
    },
    setDefaultApprover() {
      if (this.process && this.process.status === 'PENDING') {
        const currentNode = this.process.nodes[this.process.currentNodeIndex]
        if (currentNode && currentNode.approverIds.length > 0) {
          const firstApprover = currentNode.approverIds[0]
          const user = this.availableApprovers.find(u => u.userId === firstApprover)
          this.approvalForm.approverId = firstApprover
          this.approvalForm.approverName = user ? user.userName : firstApprover
        }
      }
    },
    loadTrajectories() {
      const processId = this.$route.params.processId
      axios.get(`/api/approval/trajectories/${processId}`).then(response => {
        if (response.data.success) {
          this.trajectories = response.data.data
        }
      })
    },
    approve() {
      if (!this.approvalForm.comment) {
        this.$message.warning('请输入审批意见')
        return
      }
      const data = {
        processId: this.process.processId,
        ...this.approvalForm
      }
      axios.post('/api/approval/approve', data).then(response => {
        if (response.data.success) {
          this.$message.success('审批成功！')
          this.loadDetail()
        } else {
          this.$message.error(response.data.message)
        }
      })
    },
    reject() {
      this.showRejectDialog = true
    },
    confirmReject() {
      if (!this.approvalForm.comment) {
        this.$message.warning('请输入驳回原因')
        return
      }
      const data = {
        processId: this.process.processId,
        ...this.approvalForm
      }
      axios.post('/api/approval/reject', data).then(response => {
        if (response.data.success) {
          this.$message.success('驳回成功！')
          this.showRejectDialog = false
          this.loadDetail()
        } else {
          this.$message.error(response.data.message)
        }
      })
    },
    updateForm() {
      axios.post(`/api/approval/update-form/${this.process.processId}`, this.editForm).then(response => {
        if (response.data.success) {
          this.$message.success('表单修改成功，已重新计算审批节点！')
          this.showEditForm = false
          this.loadDetail()
        } else {
          this.$message.error(response.data.message)
        }
      })
    },
    getNodeIcon(node) {
      if (node.status === 'APPROVED') return 'el-icon-circle-check'
      if (node.status === 'REJECTED') return 'el-icon-circle-close'
      return 'el-icon-circle'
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
        'PENDING': '待审批',
        'APPROVED': '已通过',
        'REJECTED': '已驳回',
        'COMPLETED': '已完成',
        'CANCELLED': '已撤回',
        'TRANSFERRED': '已转办',
        'ESCALATED': '已升级'
      }
      return map[status] || status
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
    getRejectStrategyText(strategy) {
      const map = {
        'TO_START': '退回发起人',
        'TO_PREVIOUS': '退回上一级',
        'TO_SPECIFIC': '退回指定节点'
      }
      return map[strategy] || strategy
    },
    getRejectStrategyType(strategy) {
      const map = {
        'TO_START': 'danger',
        'TO_PREVIOUS': 'warning',
        'TO_SPECIFIC': 'warning'
      }
      return map[strategy] || 'info'
    },
    getRejectRuleDescription() {
      if (!this.process) return ''
      const strategy = this.process.rejectStrategy
      if (strategy === 'TO_START') {
        return '当前驳回策略为「退回发起人」：任一节点驳回后，流程直接结束，申请被拒绝。'
      } else if (strategy === 'TO_PREVIOUS') {
        return '当前驳回策略为「退回上一级」：任一节点驳回后，流程回退到上一节点重新审批，后续节点将被重置。'
      }
      return ''
    },
    getNodeCount() {
      if (!this.process || !this.process.nodes) return 0
      return this.process.nodes.length
    },
    getCurrentNodeName() {
      if (!this.process || !this.process.nodes) return '-'
      const node = this.process.nodes[this.process.currentNodeIndex]
      return node ? node.nodeName : '-'
    },
    getRejectWarningTitle() {
      if (!this.process) return '确认驳回'
      const currentNode = this.process.nodes[this.process.currentNodeIndex]
      const nodeName = currentNode ? currentNode.nodeName : '当前节点'
      return `确认驳回「${nodeName}」？`
    },
    getRejectWarningDesc() {
      if (!this.process) return ''
      const strategy = this.process.rejectStrategy
      if (strategy === 'TO_START') {
        return '驳回后流程将直接结束，申请被拒绝，无法恢复。'
      } else if (strategy === 'TO_PREVIOUS') {
        if (this.process.currentNodeIndex === 0) {
          return '当前是第一个节点，驳回后流程将结束，申请被拒绝。'
        }
        const prevNode = this.process.nodes[this.process.currentNodeIndex - 1]
        const nodeName = prevNode ? prevNode.nodeName : '上一节点'
        return `驳回后将回退到「${nodeName}」重新审批。`
      }
      return ''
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
    }
  }
}
</script>

<style scoped>
.process-detail {
  max-width: 1200px;
  margin: 0 auto;
}
.flow-nodes {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px;
}
.flow-node-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
  max-width: 500px;
}
.flow-node {
  display: flex;
  align-items: flex-start;
  padding: 20px;
  border-radius: 8px;
  border: 2px solid #dcdfe6;
  background: #fff;
  width: 100%;
  transition: all 0.3s;
}
.flow-node.node-pending {
  border-color: #e6a23c;
  background: #fdf6ec;
}
.flow-node.node-current {
  border-color: #409eff;
  background: #ecf5ff;
  box-shadow: 0 2px 12px 0 rgba(64, 158, 255, 0.1);
}
.flow-node.node-approved {
  border-color: #67c23a;
  background: #f0f9eb;
}
.flow-node.node-rejected {
  border-color: #f56c6c;
  background: #fef0f0;
}
.node-icon {
  font-size: 32px;
  margin-right: 15px;
  color: #dcdfe6;
}
.node-pending .node-icon {
  color: #e6a23c;
}
.node-current .node-icon {
  color: #409eff;
}
.node-approved .node-icon {
  color: #67c23a;
}
.node-rejected .node-icon {
  color: #f56c6c;
}
.node-content {
  flex: 1;
}
.node-title {
  font-size: 16px;
  font-weight: bold;
  margin-bottom: 8px;
}
.node-type {
  margin-bottom: 8px;
}
.node-approvers {
  margin-bottom: 6px;
  font-size: 13px;
}
.node-approvers .label {
  color: #909399;
  margin-right: 5px;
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
.node-status {
  margin-bottom: 6px;
}
.node-timeout {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}
.node-connector {
  font-size: 24px;
  color: #dcdfe6;
  padding: 10px 0;
}
.action-card {
  border: 1px solid #e6a23c;
}
.action-card ::v-deep .el-card__header {
  background: #fdf6ec;
  border-bottom: 1px solid #e6a23c;
}
.trajectory-card {
  border: 1px solid #ebeef5;
  margin-bottom: 10px;
}
.trajectory-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.trajectory-user {
  font-weight: bold;
  font-size: 14px;
}
.trajectory-user-id {
  color: #909399;
  font-weight: normal;
  font-size: 12px;
}
.trajectory-node {
  font-size: 12px;
  color: #909399;
  margin-bottom: 5px;
}
.trajectory-comment {
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
  background: #f5f7fa;
  padding: 10px;
  border-radius: 4px;
}
</style>
