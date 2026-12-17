<template>
  <div class="student-shell">
    <header class="top-nav">
      <div class="cb-container nav-inner">
        <div class="nav-left">
          <router-link to="/" class="brand">
            <span class="brand-mark">易</span>
            <div class="brand-text">
              <strong>校园易物</strong>
              <span>Campus Barter</span>
            </div>
          </router-link>

          <nav class="nav-links">
            <router-link to="/" exact-active-class="active">物品广场</router-link>
            <router-link to="/matching" active-class="active">
              <el-icon><MagicStick /></el-icon>
              双向匹配
            </router-link>
            <router-link to="/publish" active-class="active">
              <el-icon><CirclePlus /></el-icon>
              发布闲置
            </router-link>
            <router-link v-if="auth.isLoggedIn" to="/profile" active-class="active">个人中心</router-link>
          </nav>
        </div>

        <div class="nav-right">
          <template v-if="auth.isLoggedIn && auth.user">
            <router-link v-if="auth.isAdmin" to="/admin/dashboard" class="admin-pill">
              <el-icon><Setting /></el-icon>
              管理后台
            </router-link>

            <router-link to="/notifications" class="icon-link" title="站内通知">
              <el-badge :value="auth.unreadCount" :hidden="auth.unreadCount === 0" :max="99">
                <el-icon :size="20"><Bell /></el-icon>
              </el-badge>
            </router-link>

            <el-dropdown trigger="click" @command="handleCommand">
              <div class="user-trigger">
                <el-avatar :size="32" :src="auth.user.avatar || undefined">
                  {{ auth.user.nickname.slice(0, 1) }}
                </el-avatar>
                <div class="user-brief">
                  <span class="u-name">{{ auth.user.nickname }}</span>
                  <span class="u-credit" :style="{ color: auth.user.creditLevel.badgeColor }">
                    {{ auth.user.creditLevel.name }} · {{ auth.user.creditScore }}
                  </span>
                </div>
                <el-icon><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">我的发布与资料</el-dropdown-item>
                  <el-dropdown-item command="exchanges">我的交换订单</el-dropdown-item>
                  <el-dropdown-item command="favorites">我的收藏</el-dropdown-item>
                  <el-dropdown-item command="credit">信用中心与流水</el-dropdown-item>
                  <el-dropdown-item v-if="auth.isAdmin" divided command="admin">进入管理后台</el-dropdown-item>
                  <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>

          <template v-else>
            <el-button text @click="router.push('/login')">登录</el-button>
            <el-button type="primary" round @click="router.push('/register')">学生注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="main-content">
      <router-view />
    </main>

    <footer class="site-footer">
      <div class="cb-container footer-inner">
        <span>校园二手物品以物换物交换平台 · 绿色循环 · 诚信互换</span>
        <span>基于 Spring Boot 3 + Vue 3 前后端分离架构</span>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

onMounted(() => {
  if (auth.isLoggedIn) {
    auth.refreshUnread()
  }
})

async function handleCommand(cmd: string) {
  if (cmd === 'profile') router.push('/profile?tab=items')
  else if (cmd === 'exchanges') router.push('/profile?tab=exchanges')
  else if (cmd === 'favorites') router.push('/profile?tab=favorites')
  else if (cmd === 'credit') router.push('/profile?tab=credit')
  else if (cmd === 'admin') router.push('/admin/dashboard')
  else if (cmd === 'logout') {
    await auth.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  }
}
</script>

<style scoped>
.student-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.top-nav {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--cb-border);
}

.nav-inner {
  height: 66px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.nav-left {
  display: flex;
  align-items: center;
  gap: 28px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: linear-gradient(135deg, #0f766e, #14b8a6);
  color: #fff;
  font-size: 19px;
  font-weight: 800;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(15, 118, 110, 0.25);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand-text strong {
  font-size: 16px;
  color: var(--cb-text);
}

.brand-text span {
  font-size: 11px;
  color: var(--cb-text-muted);
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 6px;
}

.nav-links a {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 7px 14px;
  border-radius: 999px;
  font-size: 14px;
  font-weight: 600;
  color: var(--cb-text-secondary);
  transition: all 0.2s;
}

.nav-links a:hover,
.nav-links a.active {
  color: var(--cb-primary);
  background: var(--cb-primary-soft);
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.admin-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  border-radius: 999px;
  background: #0f172a;
  color: #fff;
  font-size: 12px;
  font-weight: 600;
}

.icon-link {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--cb-text-secondary);
  transition: background 0.15s;
}

.icon-link:hover {
  background: #f1f5f9;
  color: var(--cb-primary);
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 999px;
  transition: background 0.15s;
}

.user-trigger:hover {
  background: #f1f5f9;
}

.user-brief {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.u-name {
  font-size: 13px;
  font-weight: 600;
}

.u-credit {
  font-size: 11px;
  font-weight: 600;
}

.main-content {
  flex: 1;
  padding: 20px 0 48px;
}

.site-footer {
  border-top: 1px solid var(--cb-border);
  background: #fff;
  padding: 18px 0;
}

.footer-inner {
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 12px;
  color: var(--cb-text-muted);
}

@media (max-width: 820px) {
  .brand-text span,
  .user-brief {
    display: none;
  }
  .nav-left {
    gap: 10px;
  }
  .nav-links a {
    padding: 6px 10px;
    font-size: 13px;
  }
}
</style>
