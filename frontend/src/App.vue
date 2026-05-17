<template>
  <div id="app">
    <el-container>
      <el-header style="background: #409EFF; color: white; padding: 0 20px;">
        <div style="display: flex; align-items: center; justify-content: space-between; height: 100%;">
          <h2 style="margin: 0;">多人协同审批系统</h2>
          <el-menu
            mode="horizontal"
            :default-active="$route.path"
            background-color="#409EFF"
            text-color="#fff"
            active-text-color="#ffd04b"
            router
          >
            <el-menu-item index="/">流程列表</el-menu-item>
            <el-menu-item index="/create">发起申请</el-menu-item>
            <el-menu-item index="/node-config">节点配置</el-menu-item>
            <el-menu-item index="/timeout">超时管理</el-menu-item>
          </el-menu>
        </div>
      </el-header>
      <el-main style="padding: 20px;">
        <router-view />
      </el-main>
    </el-container>
  </div>
</template>

<script>
export default {
  name: 'App'
}
</script>

<style>
#app {
  font-family: Avenir, Helvetica, Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  color: #2c3e50;
}
.el-header {
  height: 60px !important;
  line-height: 60px;
}
</style>
