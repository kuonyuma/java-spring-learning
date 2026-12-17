<template>
  <div class="cb-container notice-page">
    <div class="cb-card notice-card">
      <div class="n-head">
        <div>
          <h1 class="cb-section-title">站内消息通知</h1>
          <span class="cb-muted">及时获取交换意向、协商留言、审核结果与信用分变动提醒</span>
        </div>
        <div class="n-actions">
          <el-switch v-model="unreadOnly" active-text="仅看未读" @change="load" />
          <el-button type="primary" plain size="small" @click="readAll">全部标为已读</el-button>
        </div>
      </div>

      <el-empty v-if="!loading && list.length === 0" description="暂无消息通知" />

      <div v-else class="n-list" v-loading="loading">
        <div
          v-for="n in list"
          :key="n.id"
          class="n-item"
          :class="{ unread: !n.isRead }"
          @click="openNotice(n)"
        >
          <div class="n-item-top">
            <div class="n-title-wrap">
              <span v-if="!n.isRead" class="dot" />
              <el-tag size="small" effect="plain">{{ typeLabel(n.type) }}</el-tag>
              <strong>{{ n.title }}</strong>
            </div>
            <span class="cb-muted">{{ n.createdAt }}</span>
          </div>
          <p class="n-content">{{ n.content }}</p>
        </div>
      </div>

      <div v-if="total > size" style="margin-top: 18px; display: flex; justify-content: center">
        <el-pagination v-model:current-page="page" :page-size="size" :total="total" layout="prev, pager, next" @current-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { notificationApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import type { NotificationItem } from '@/types'

const router = useRouter()
const auth = useAuthStore()

const list = ref<NotificationItem[]>([])
const loading = ref(false)
const unreadOnly = ref(false)
const page = ref(1)
const size = 15
const total = ref(0)

function typeLabel(t: string) {
  const map: Record<string, string> = {
    EXCHANGE: '交换进度',
    MESSAGE: '协商留言',
    REVIEW: '互评提醒',
    CREDIT: '信用变动',
    AUDIT: '审核结果',
    REPORT: '举报反馈',
    SYSTEM: '系统通知'
  }
  return map[t] || t
}

async function load() {
  loading.value = true
  try {
    const res = await notificationApi.list({ unreadOnly: unreadOnly.value || undefined, page: page.value, size })
    list.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function openNotice(n: NotificationItem) {
  if (!n.isRead) {
    await notificationApi.markRead(n.id)
    n.isRead = true
    auth.refreshUnread()
  }
  if (n.refType === 'EXCHANGE' && n.refId) router.push(`/exchanges/${n.refId}`)
  else if (n.refType === 'ITEM' && n.refId) router.push(`/items/${n.refId}`)
  else if (n.refType === 'CREDIT') router.push('/profile?tab=credit')
  else if (n.refType === 'REPORT') router.push('/profile?tab=reports')
}

async function readAll() {
  await notificationApi.markAllRead()
  ElMessage.success('已全部标为已读')
  await Promise.all([load(), auth.refreshUnread()])
}

onMounted(load)
</script>

<style scoped>
.notice-card {
  max-width: 900px;
  margin: 0 auto;
  padding: 24px 28px;
}

.n-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f1f5f9;
  margin-bottom: 14px;
}

.n-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.n-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.n-item {
  padding: 14px 16px;
  border-radius: 10px;
  border: 1px solid var(--cb-border);
  cursor: pointer;
  transition: all 0.15s;
}

.n-item.unread {
  background: var(--cb-primary-soft);
  border-color: rgba(15, 118, 110, 0.3);
}

.n-item:hover {
  border-color: var(--cb-primary);
}

.n-item-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.n-title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #ef4444;
}

.n-content {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--cb-text-secondary);
}
</style>
