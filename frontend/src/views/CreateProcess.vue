<template>
  <div class="create-process">
    <el-row :gutter="20">
      <el-col :span="14">
        <el-card class="box-card">
          <div slot="header" class="clearfix">
            <span>发起审批申请</span>
          </div>
          <el-form :model="form" label-width="120px" ref="form">
            <el-form-item label="流程名称">
              <el-input v-model="form.processName" placeholder="请输入流程名称"></el-input>
            </el-form-item>
            <el-form-item label="申请人ID">
              <el-input v-model="form.initiatorId" placeholder="请输入申请人ID"></el-input>
            </el-form-item>
            <el-form-item label="申请人姓名">
              <el-input v-model="form.initiatorName" placeholder="请输入申请人姓名"></el-input>
            </el-form-item>
            <el-form-item label="申请金额">
              <el-input-number v-model="form.formData.amount" :min="0" :step="100" @change="previewNodes"></el-input-number>
              <span style="margin-left: 10px; color: #909399;">
                (金额&lt;1000: 1级审批 | 1000≤金额&lt;10000: 2级审批 | 金额≥10000: 3级审批)
              </span>
            </el-form-item>
            <el-form-item label="申请事由">
              <el-input type="textarea" v-model="form.formData.reason" :rows="3" placeholder="请输入申请事由"></el-input>
            </el-form-item>
            <el-form-item label="驳回策略">
              <el-select v-model="form.rejectStrategy" placeholder="请选择驳回策略">
                <el-option label="退回发起人" value="TO_START"></el-option>
                <el-option label="退回上一级" value="TO_PREVIOUS"></el-option>
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="submitForm">提交申请</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card class="box-card">
          <div slot="header" class="clearfix">
            <span>审批节点预览</span>
            <el-tag type="info" size="mini">共 {{ previewNodes.length }} 个节点</el-tag>
          </div>
          <el-steps direction="vertical" :active="-1" finish-status="success" v-loading="previewLoading">
            <el-step v-for="(node, index) in previewNodes" :key="node.nodeId" :title="node.nodeName">
              <template slot="description">
                <div class="node-preview">
                  <el-tag size="mini" :type="getNodeTypeColor(node.nodeType)">{{ getNodeTypeText(node.nodeType) }}</el-tag>
                  <p><strong>审批人:</strong> {{ node.approverIds.join(', ') }}</p>
                  <p><strong>超时时间:</strong> {{ node.timeoutMinutes }} 分钟</p>
                  <p v-if="!node.allowWithdraw"><el-tag size="mini" type="danger">不允许撤回</el-tag></p>
                  <p v-else><el-tag size="mini" type="success">允许撤回</el-tag></p>
                </div>
              </template>
            </el-step>
          </el-steps>
          <el-empty v-if="previewNodes.length === 0" description="调整金额后预览节点" :image-size="80"></el-empty>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import axios from 'axios'

export default {
  name: 'CreateProcess',
  data() {
    return {
      form: {
        processName: '',
        initiatorId: 'user001',
        initiatorName: '张三',
        formData: {
          amount: 500,
          reason: ''
        },
        rejectStrategy: 'TO_START'
      },
      previewNodes: [],
      previewLoading: false
    }
  },
  mounted() {
    this.previewNodes()
  },
  methods: {
    previewNodes() {
      this.previewLoading = true
      axios.post('/api/approval/preview-nodes', this.form.formData).then(response => {
        if (response.data.success) {
          this.previewNodes = response.data.data
        }
      }).finally(() => {
        this.previewLoading = false
      })
    },
    submitForm() {
      if (!this.form.processName) {
        this.$message.warning('请输入流程名称')
        return
      }
      axios.post('/api/approval/process', this.form).then(response => {
        if (response.data.success) {
          this.$message.success('申请提交成功！')
          this.$router.push('/')
        } else {
          this.$message.error(response.data.message || '提交失败')
        }
      }).catch(error => {
        this.$message.error('提交失败: ' + error.message)
      })
    },
    resetForm() {
      this.$refs.form.resetFields()
      this.form.formData.amount = 500
      this.previewNodes()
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
    getNodeTypeColor(type) {
      const map = {
        'SERIAL': '',
        'PARALLEL': 'primary',
        'COUNTERSIGN': 'warning',
        'OR_SIGN': 'success'
      }
      return map[type] || ''
    }
  }
}
</script>

<style scoped>
.create-process {
  max-width: 1400px;
  margin: 0 auto;
}
.node-preview {
  font-size: 12px;
  line-height: 1.8;
  padding: 8px 0;
}
.node-preview p {
  margin: 4px 0;
}
</style>
