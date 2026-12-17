<template>
  <div class="admin-shell">
    <aside class="admin-sidebar">
      <div class="sidebar-brand">
        <span class="mark">管</span>
        <div>
          <strong>校园易物后台</strong>
          <span>Admin Console</span>
        </div>
      </div>

      <el-menu
        :default-active="route.path"
        router
        background-color="#0f172a"
        text-color="#cbd5e1"
        active-text-color="#2dd4bf"
        class="sidebar-menu"
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据统计看板</span>
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon>
          <span>用户与认证管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/content">
          <el-icon><Goods /></el-icon>
          <span>物品与分类标签</span>
        </el-menu-item>
        <el-menu-item index="/admin/orders">
          <el-icon><Switch /></el-icon>
          <span>订单与纠纷仲裁</span>
        </el-menu-item>
        <el-menu-item index="/admin/governance">
          <el-icon><Warning /></el-icon>
          <span>评价与举报管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/settings">
          <el-icon><Setting /></el-icon>
          <span>系统参数与配置</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <el-button type="primary" plain style="width: 100%" @click="router.push('/')">
          <el-icon><Back /></el-icon>
          返回学生前台
        </el-button>
      </div>
    </aside>

    <div class="admin-main">
      <header class="admin-header">
        <h2 class="page-heading">{{ pageTitle }}</h2>
        <div class="header-actions">
          <span class="admin-name">{{ auth.user?.nickname }}（{{ auth.user?.studentNo }}）</span>
          <el-button size="small" @click="doLogout">退出登录</el-button>
        </div>
      </header>

      <div class="admin-body">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const titleMap: Record<string, string> = {
  '/admin/dashboard': '数据统计看板（ECharts）',
  '/admin/users': '用户管理、学号认证审核与信用调整',
  '/admin/content': '内容管理（物品审核、分类与标签库）',
  '/admin/orders': '交换订单监管与纠纷仲裁',
  '/admin/governance': '评价审核与违规举报受理',
  '/admin/settings': '系统设置（轮播图、公告与积分规则）'
}

const pageTitle = computed(() => titleMap[route.path] || '平台管理后台')

async function doLogout() {
  await auth.logout()
  ElMessage.success('已退出管理后台')
  router.push('/login')
}
</script>

<style scoped>
.admin-shell {
  min-height: 100vh;
  display: flex;
  background: #f1f5f9;
}

.admin-sidebar {
  width: 236px;
  background: #0f172a;
  color: #fff;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.sidebar-brand {
  height: 64px;
  padding: 0 18px;
  display: flex;
  align-items: center;
  gap: 10px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.sidebar-brand .mark {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: linear-gradient(135deg, #14b8a6, #0f766e);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 17px;
}

.sidebar-brand strong {
  display: block;
  font-size: 15px;
}

.sidebar-brand span {
  font-size: 11px;
  color: #94a3b8;
}

.sidebar-menu {
  border-right: none;
  flex: 1;
  padding-top: 10px;
}

.sidebar-footer {
  padding: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.admin-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.admin-header {
  height: 64px;
  background: #fff;
  border-bottom: 1px solid var(--cb-border);
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page-heading {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.admin-name {
  font-size: 13px;
  color: var(--cb-text-secondary);
}

.admin-body {
  padding: 20px 24px 36px;
  flex: 1;
}
</style>
