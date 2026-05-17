<template>
  <div class="node-config">
    <el-card class="box-card">
      <div slot="header" class="clearfix" style="display: flex; justify-content: space-between; align-items: center;">
        <span>审批节点配置</span>
        <div>
          <el-button type="primary" @click="addNode">添加节点</el-button>
          <el-button type="success" @click="simulateExecution" :disabled="nodes.length === 0">模拟执行</el-button>
          <el-button type="warning" @click="resetConfig">重置</el-button>
        </div>
      </div>

      <div class="config-area">
        <el-row :gutter="20">
          <el-col :span="14">
            <h3>节点列表 ({{ nodes.length }} 个节点)</h3>
            <el-steps direction="vertical" :active="-1" finish-status="success" class="node-steps">
              <el-step
                v-for="(node, index) in nodes"
                :key="node.nodeId"
                :title="`第${index + 1}节点: ${node.nodeName}`"
                :icon="getNodeIcon(node.nodeType)"
              >
                <template slot="description">
                  <div class="node-config-card">
                    <el-form :model="node" label-width="90px" size="mini">
                      <el-form-item label="节点名称">
                        <el-input v-model="node.nodeName" placeholder="请输入节点名称"></el-input>
                      </el-form-item>
                      <el-form-item label="节点类型">
                        <el-select v-model="node.nodeType" @change="onNodeTypeChange(node)">
                          <el-option label="串行审批" value="SERIAL"></el-option>
                          <el-option label="并行审批" value="PARALLEL"></el-option>
                          <el-option label="会签" value="COUNTERSIGN"></el-option>
                          <el-option label="或签" value="OR_SIGN"></el-option>
                        </el-select>
                      </el-form-item>
                      <el-form-item label="审批人">
                        <el-select
                          v-model="node.approverIds"
                          multiple
                          filterable
                          placeholder="选择审批人"
                          style="width: 100%;"
                        >
                          <el-option
                            v-for="user in availableUsers"
                            :key="user.userId"
                            :label="`${user.userName} (${user.role})`"
                            :value="user.userId"
                          ></el-option>
                        </el-select>
                      </el-form-item>
                      <el-form-item label="超时时间">
                        <el-input-number v-model="node.timeoutMinutes" :min="1" :max="10080" style="width: 100%;"></el-input-number>
                        <span style="color: #909399; font-size: 12px;">分钟</span>
                      </el-form-item>
                      <el-form-item label="允许撤回">
                        <el-switch v-model="node.allowWithdraw"></el-switch>
                      </el-form-item>
                      <el-form-item>
                        <el-button type="danger" size="mini" @click="removeNode(index)" :disabled="nodes.length === 1">删除节点</el-button>
                        <el-button size="mini" @click="moveUp(index)" :disabled="index === 0">上移</el-button>
                        <el-button size="mini" @click="moveDown(index)" :disabled="index === nodes.length - 1">下移</el-button>
                      </el-form-item>
                    </el-form>
                    <div class="node-type-desc">
                      <el-alert
                        :title="getNodeTypeDesc(node.nodeType)"
                        :type="getNodeTypeAlertType(node.nodeType)"
                        :closable="false"
                        show-icon
                      >
                      </el-alert>
                    </div>
                  </div>
                </template>
              </el-step>
            </el-steps>
            <el-empty v-if="nodes.length === 0" description="点击上方'添加节点'按钮开始配置"></el-empty>
          </el-col>

          <el-col :span="10">
            <h3>节点类型说明</h3>
            <el-card class="desc-card" v-for="type in nodeTypes" :key="type.value">
              <div slot="header">
                <el-tag :type="type.color" size="medium">{{ type.label }}</el-tag>
              </div>
              <p><strong>执行规则：</strong>{{ type.rule }}</p>
              <p><strong>适用场景：</strong>{{ type.scenario }}</p>
            </el-card>
          </el-col>
        </el-row>
      </div>
    </el-card>

    <el-dialog title="模拟执行结果" :visible.sync="simulateDialogVisible" width="900px" top="5vh">
      <div class="simulation-result">
        <h3>当前配置的审批流程</h3>
        <el-steps :active="simulationResult.currentStep" finish-status="success" class="simulation-steps">
          <el-step
            v-for="(node, index) in simulationResult.nodes"
            :key="node.nodeId"
            :title="node.nodeName"
            :status="node.stepStatus"
          >
            <template slot="description">
              <div class="simulation-node-desc">
                <el-tag size="mini" :type="getNodeTypeAlertType(node.nodeType)">
                  {{ getNodeTypeLabel(node.nodeType) }}
                </el-tag>
                <p>审批人: {{ node.approverIds.join(', ') }}</p>
                <p v-if="node.simulationAction" style="margin-top: 8px;">
                  <span :class="node.simulationAction === 'APPROVED' ? 'text-success' : 'text-danger'">
                    {{ node.simulationAction === 'APPROVED' ? '✓ 已通过' : '✗ 已驳回' }}
                  </span>
                  <span v-if="node.simulationBy"> by {{ node.simulationBy }}</span>
                </p>
              </div>
            </template>
          </el-step>
        </el-steps>

        <div v-if="simulationResult.completed" style="margin-top: 20px;">
          <el-alert
            :title="simulationResult.success ? '🎉 审批流程已全部通过！' : '❌ 审批流程已驳回'"
            :type="simulationResult.success ? 'success' : 'error'"
            :closable="false"
            show-icon
          ></el-alert>
        </div>

        <div style="margin-top: 20px;">
          <h3>审批执行轨迹</h3>
          <el-timeline>
            <el-timeline-item
              v-for="(trajectory, index) in simulationResult.trajectories"
              :key="index"
              :timestamp="trajectory.time"
              :type="trajectory.type"
            >
              <h4>{{ trajectory.title }}</h4>
              <p>{{ trajectory.description }}</p>
            </el-timeline-item>
          </el-timeline>
        </div>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button @click="simulateDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="simulateExecution">重新模拟</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'NodeConfig',
  data() {
    return {
      nodes: [],
      availableUsers: [
        { userId: 'manager1', userName: '张经理', role: '部门主管' },
        { userId: 'manager2', userName: '李经理', role: '部门主管' },
        { userId: 'finance1', userName: '王会计', role: '财务' },
        { userId: 'finance2', userName: '赵出纳', role: '财务' },
        { userId: 'finance3', userName: '孙财务总监', role: '财务总监' },
        { userId: 'ceo1', userName: '刘总', role: '总经理' },
        { userId: 'ceo2', userName: '陈总', role: '副总经理' },
        { userId: 'hr1', userName: '周人事', role: '人事' }
      ],
      nodeTypes: [
        { value: 'SERIAL', label: '串行审批', color: '', rule: '按顺序依次审批，上一个审批通过后才能进入下一个', scenario: '需要层层审批的常规流程' },
        { value: 'PARALLEL', label: '并行审批', color: 'primary', rule: '多个审批人同时审批，任意一人通过即可进入下一节点', scenario: '需要快速审批，多人中只要一人同意即可' },
        { value: 'COUNTERSIGN', label: '会签', color: 'warning', rule: '所有审批人必须全部通过才能进入下一节点，一人驳回则节点驳回', scenario: '重要决策需要所有相关方一致同意' },
        { value: 'OR_SIGN', label: '或签', color: 'success', rule: '多个审批人中只要有一人通过即可，优先级高的先审批', scenario: '多位领导中只要一位同意即可' }
      ],
      simulateDialogVisible: false,
      simulationResult: {
        nodes: [],
        currentStep: 0,
        completed: false,
        success: false,
        trajectories: []
      }
    }
  },
  methods: {
    generateUUID() {
      return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
        const r = Math.random() * 16 | 0
        const v = c === 'x' ? r : (r & 0x3 | 0x8)
        return v.toString(16)
      })
    },
    addNode() {
      const newNode = {
        nodeId: this.generateUUID(),
        nodeName: `新节点${this.nodes.length + 1}`,
        nodeType: 'SERIAL',
        nodeOrder: this.nodes.length + 1,
        approverIds: [],
        approvedApproverIds: [],
        status: 'PENDING',
        timeoutMinutes: 60,
        allowWithdraw: true
      }
      this.nodes.push(newNode)
    },
    removeNode(index) {
      this.nodes.splice(index, 1)
      this.updateNodeOrders()
    },
    moveUp(index) {
      if (index > 0) {
        const temp = this.nodes[index]
        this.nodes[index] = this.nodes[index - 1]
        this.nodes[index - 1] = temp
        this.updateNodeOrders()
      }
    },
    moveDown(index) {
      if (index < this.nodes.length - 1) {
        const temp = this.nodes[index]
        this.nodes[index] = this.nodes[index + 1]
        this.nodes[index + 1] = temp
        this.updateNodeOrders()
      }
    },
    updateNodeOrders() {
      this.nodes.forEach((node, index) => {
        node.nodeOrder = index + 1
      })
    },
    onNodeTypeChange(node) {
      if (node.nodeType === 'COUNTERSIGN' && node.approverIds.length < 2) {
        this.$message.warning('会签节点建议至少配置2个审批人')
      }
    },
    resetConfig() {
      this.$confirm('确定要重置所有配置吗？', '提示', {
        type: 'warning'
      }).then(() => {
        this.nodes = []
      }).catch(() => {})
    },
    getNodeIcon(nodeType) {
      const icons = {
        'SERIAL': 'el-icon-s-order',
        'PARALLEL': 'el-icon-s-grid',
        'COUNTERSIGN': 'el-icon-s-custom',
        'OR_SIGN': 'el-icon-s-release'
      }
      return icons[nodeType] || 'el-icon-document'
    },
    getNodeTypeDesc(nodeType) {
      const descs = {
        'SERIAL': '串行审批：按顺序逐个审批，需全部通过',
        'PARALLEL': '并行审批：多人同时审批，任意一人通过即可',
        'COUNTERSIGN': '会签：所有人必须全部通过，一人驳回即驳回',
        'OR_SIGN': '或签：多人中任意一人通过即可'
      }
      return descs[nodeType] || ''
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
    getNodeTypeLabel(nodeType) {
      const labels = {
        'SERIAL': '串行审批',
        'PARALLEL': '并行审批',
        'COUNTERSIGN': '会签',
        'OR_SIGN': '或签'
      }
      return labels[nodeType] || nodeType
    },
    getUserName(userId) {
      const user = this.availableUsers.find(u => u.userId === userId)
      return user ? user.userName : userId
    },
    simulateExecution() {
      if (this.nodes.length === 0) {
        this.$message.warning('请先添加节点')
        return
      }

      const invalidNodes = this.nodes.filter(n => n.approverIds.length === 0)
      if (invalidNodes.length > 0) {
        this.$message.warning(`第${invalidNodes.map(n => n.nodeOrder).join('、')}节点还未配置审批人`)
        return
      }

      const simNodes = JSON.parse(JSON.stringify(this.nodes))
      const trajectories = []
      let currentStep = 0
      let success = true
      let completed = false

      trajectories.push({
        title: '发起审批申请',
        description: '流程已启动，开始进入审批流程',
        type: 'primary',
        time: this.formatTime(new Date())
      })

      for (let i = 0; i < simNodes.length; i++) {
        const node = simNodes[i]
        currentStep = i
        node.stepStatus = 'process'

        const randomResult = Math.random() > 0.3
        const randomApprover = node.approverIds[Math.floor(Math.random() * node.approverIds.length)]
        const approverName = this.getUserName(randomApprover)

        if (node.nodeType === 'COUNTERSIGN') {
          const allApprove = Math.random() > 0.4
          if (allApprove) {
            node.simulationAction = 'APPROVED'
            node.simulationBy = node.approverIds.map(id => this.getUserName(id)).join('、')
            node.stepStatus = 'finish'
            trajectories.push({
              title: `${node.nodeName} - 会签通过`,
              description: `所有审批人（${node.simulationBy}）一致通过`,
              type: 'success',
              time: this.formatTime(new Date(Date.now() + (i + 1) * 60000))
            })
          } else {
            node.simulationAction = 'REJECTED'
            node.simulationBy = approverName
            node.stepStatus = 'error'
            success = false
            trajectories.push({
              title: `${node.nodeName} - 会签驳回`,
              description: `${approverName} 驳回了申请，会签失败`,
              type: 'danger',
              time: this.formatTime(new Date(Date.now() + (i + 1) * 60000))
            })
            break
          }
        } else {
          if (randomResult) {
            node.simulationAction = 'APPROVED'
            node.simulationBy = approverName
            node.stepStatus = 'finish'
            trajectories.push({
              title: `${node.nodeName} - 通过`,
              description: `${approverName} 审批通过`,
              type: 'success',
              time: this.formatTime(new Date(Date.now() + (i + 1) * 60000))
            })
          } else {
            node.simulationAction = 'REJECTED'
            node.simulationBy = approverName
            node.stepStatus = 'error'
            success = false
            trajectories.push({
              title: `${node.nodeName} - 驳回`,
              description: `${approverName} 驳回了申请，原因：不符合要求`,
              type: 'danger',
              time: this.formatTime(new Date(Date.now() + (i + 1) * 60000))
            })
            break
          }
        }
      }

      completed = true
      if (success) {
        trajectories.push({
          title: '审批完成',
          description: '所有节点审批通过，流程已完成',
          type: 'success',
          time: this.formatTime(new Date(Date.now() + (simNodes.length + 1) * 60000))
        })
      }

      this.simulationResult = {
        nodes: simNodes,
        currentStep: success ? simNodes.length : currentStep,
        completed,
        success,
        trajectories
      }
      this.simulateDialogVisible = true
    },
    formatTime(date) {
      return date.toLocaleString('zh-CN', {
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit'
      })
    }
  }
}
</script>

<style scoped>
.node-config {
  max-width: 1400px;
  margin: 0 auto;
}
.node-steps {
  margin-top: 20px;
}
.node-config-card {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
  margin-top: 10px;
}
.node-type-desc {
  margin-top: 10px;
}
.desc-card {
  margin-bottom: 15px;
}
.simulation-steps {
  margin: 20px 0;
}
.simulation-node-desc {
  font-size: 12px;
  line-height: 1.6;
}
.text-success {
  color: #67c23a;
  font-weight: bold;
}
.text-danger {
  color: #f56c6c;
  font-weight: bold;
}
.simulation-result {
  max-height: 70vh;
  overflow-y: auto;
}
</style>
