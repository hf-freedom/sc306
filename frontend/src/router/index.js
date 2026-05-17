import Vue from 'vue'
import VueRouter from 'vue-router'
import ProcessList from '../views/ProcessList.vue'
import CreateProcess from '../views/CreateProcess.vue'
import ProcessDetail from '../views/ProcessDetail.vue'
import NodeConfig from '../views/NodeConfig.vue'
import TimeoutApproval from '../views/TimeoutApproval.vue'

Vue.use(VueRouter)

const routes = [
  {
    path: '/',
    name: 'ProcessList',
    component: ProcessList
  },
  {
    path: '/create',
    name: 'CreateProcess',
    component: CreateProcess
  },
  {
    path: '/detail/:processId',
    name: 'ProcessDetail',
    component: ProcessDetail
  },
  {
    path: '/node-config',
    name: 'NodeConfig',
    component: NodeConfig
  },
  {
    path: '/timeout',
    name: 'TimeoutApproval',
    component: TimeoutApproval
  }
]

const router = new VueRouter({
  mode: 'history',
  base: process.env.BASE_URL,
  routes
})

export default router
