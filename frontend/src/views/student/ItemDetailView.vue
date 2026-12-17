<template>
  <div class="cb-container detail-page">
    <div style="margin-bottom: 14px">
      <el-button text @click="router.back()">
        <el-icon><ArrowLeft /></el-icon>
        返回上一页
      </el-button>
    </div>

    <div v-if="loading" class="cb-card" style="padding: 28px">
      <el-skeleton :rows="8" animated />
    </div>

    <template v-else-if="item">
      <div class="detail-grid">
        <!-- 左侧：图片轮播与缩略图 -->
        <div class="gallery-card cb-card">
          <el-carousel v-if="item.images.length > 0" ref="carouselRef" height="390px" :autoplay="false" indicator-position="outside">
            <el-carousel-item v-for="(img, idx) in item.images" :key="img + idx">
              <el-image
                :src="img"
                :preview-src-list="item.images"
                :initial-index="idx"
                fit="contain"
                style="width: 100%; height: 100%; background: #f8fafc"
              />
            </el-carousel-item>
          </el-carousel>

          <div v-if="item.images.length > 1" class="thumb-strip">
            <img
              v-for="(img, idx) in item.images"
              :key="idx"
              :src="img"
              class="thumb-pic"
              @click="carouselRef?.setActiveItem(idx)"
            />
          </div>
        </div>

        <!-- 右侧：核心信息、期望标签与操作 -->
        <div class="info-col">
          <div class="cb-card info-card">
            <div class="top-tags">
              <el-tag type="success" effect="plain">{{ item.categoryName }}</el-tag>
              <el-tag type="info" effect="plain">{{ item.conditionLabel }}</el-tag>
              <el-tag :type="statusTagType(item.status)">{{ item.statusLabel }}</el-tag>
              <span class="cb-muted" style="margin-left: auto">
                浏览 {{ item.viewCount }} · 收藏 {{ item.favoriteCount }}
              </span>
            </div>

            <h1 class="item-title">{{ item.title }}</h1>

            <div class="desired-callout">
              <div class="callout-head">
                <el-icon><Switch /></el-icon>
                <strong>期望换取的物品与标签</strong>
              </div>
              <p class="callout-desc">{{ item.desiredDesc }}</p>
              <div v-if="item.desiredTags.length > 0" class="tag-chips">
                <el-tag v-for="t in item.desiredTags" :key="t.id" type="warning" effect="light" round>
                  期望：# {{ t.name }}
                </el-tag>
              </div>
            </div>

            <div v-if="item.ownTags.length > 0" class="own-tags-wrap">
              <span class="cb-muted">物品标签：</span>
              <el-tag v-for="t in item.ownTags" :key="t.id" size="small" effect="plain" round>
                # {{ t.name }}
              </el-tag>
            </div>

            <div class="desc-block">
              <h3>物品成色与详情说明</h3>
              <p>{{ item.description }}</p>
            </div>

            <div v-if="item.auditRemark" class="audit-tip">
              <el-alert :title="'审核/状态备注：' + item.auditRemark" type="warning" :closable="false" show-icon />
            </div>

            <!-- 操作按钮 -->
            <div class="action-bar">
              <template v-if="isOwner">
                <el-button type="primary" size="large" @click="router.push(`/items/${item.id}/edit`)">编辑物品</el-button>
                <el-button size="large" @click="router.push('/profile?tab=items')">管理我的发布</el-button>
              </template>
              <template v-else>
                <el-button
                  type="primary"
                  size="large"
                  :disabled="item.status !== 'ON_SHELF'"
                  style="flex: 1"
                  @click="openExchange"
                >
                  <el-icon><Switch /></el-icon>
                  {{ item.status === 'ON_SHELF' ? '发起交换意向' : `当前不可交换（${item.statusLabel}）` }}
                </el-button>
                <el-button size="large" :type="item.favorited ? 'warning' : 'default'" plain @click="toggleFavorite">
                  <el-icon><StarFilled v-if="item.favorited" /><Star v-else /></el-icon>
                  {{ item.favorited ? '已收藏' : '收藏' }}
                </el-button>
                <el-button size="large" text type="danger" @click="openReport('ITEM', item.id)">
                  <el-icon><Warning /></el-icon>
                  举报
                </el-button>
              </template>
            </div>
          </div>

          <!-- 发布者信用卡片 -->
          <div class="cb-card owner-card">
            <div class="owner-top">
              <el-avatar :size="48" :src="item.owner.avatar || undefined">
                {{ item.owner.nickname.slice(0, 1) }}
              </el-avatar>
              <div class="owner-meta">
                <div class="owner-line">
                  <strong>{{ item.owner.nickname }}</strong>
                  <el-tag v-if="item.owner.certStatus === 'VERIFIED'" type="success" size="small" round>学号已认证</el-tag>
                  <el-tag v-else type="info" size="small" round>{{ item.owner.certStatusLabel }}</el-tag>
                </div>
                <div class="cb-muted">
                  {{ item.owner.campus || '主校区' }} · 已成功交换 {{ item.owner.completedExchanges }} 次
                </div>
              </div>
              <div class="credit-box" :style="{ borderColor: item.owner.creditLevel.badgeColor }">
                <div class="score" :style="{ color: item.owner.creditLevel.badgeColor }">{{ item.owner.creditScore }}</div>
                <div class="lvl">{{ item.owner.creditLevel.name }}</div>
              </div>
            </div>

            <div class="owner-foot">
              <el-button text type="primary" @click="openOwnerReviews">查看发布者历史评价</el-button>
              <el-button v-if="!isOwner" text type="danger" @click="openReport('USER', item.owner.id)">举报该用户</el-button>
            </div>
          </div>
        </div>
      </div>
    </template>

    <!-- 发起交换弹窗 -->
    <ExchangeOfferDialog
      v-model="offerDialog"
      :target-item="item ? { id: item.id, title: item.title, coverImage: item.images[0] || '', desiredDesc: item.desiredDesc } : null"
      @created="(orderId) => router.push(`/exchanges/${orderId}`)"
    />

    <!-- 举报弹窗 -->
    <el-dialog v-model="reportDialog" title="提交违规举报" width="480px">
      <el-form label-position="top">
        <el-form-item label="举报类型" required>
          <el-select v-model="reportForm.reasonCategory" style="width: 100%">
            <el-option label="违禁品/违规发布" value="违禁品/违规发布" />
            <el-option label="虚假描述/成色夸大" value="虚假描述/成色夸大" />
            <el-option label="恶意爽约/欺诈行为" value="恶意爽约/欺诈行为" />
            <el-option label="骚扰辱骂/不良言论" value="骚扰辱骂/不良言论" />
            <el-option label="其他违规问题" value="其他违规问题" />
          </el-select>
        </el-form-item>
        <el-form-item label="情况说明" required>
          <el-input v-model="reportForm.description" type="textarea" :rows="4" placeholder="请详细描述违规情况，管理员核实后将向您反馈处理结果" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportDialog = false">取消</el-button>
        <el-button type="danger" :loading="reportSubmitting" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>

    <!-- 发布者历史评价抽屉 -->
    <el-drawer v-model="reviewsDrawer" title="发布者收到的交换评价" size="420px">
      <el-empty v-if="ownerReviews.length === 0" description="该同学暂无公开评价记录" />
      <div v-else class="review-list">
        <div v-for="r in ownerReviews" :key="r.id" class="review-card">
          <div class="r-head">
            <strong>{{ r.reviewerNickname }}</strong>
            <span class="cb-muted">{{ r.createdAt }}</span>
          </div>
          <div class="r-rates">
            <span>综合评分：<el-rate :model-value="r.rating" disabled size="small" /></span>
            <span>成色相符：<el-rate :model-value="r.conditionMatch" disabled size="small" /></span>
          </div>
          <p class="r-comment">{{ r.comment }}</p>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { itemApi, reportApi, userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import ExchangeOfferDialog from '@/components/ExchangeOfferDialog.vue'
import type { ItemDetail, ItemStatus, ReviewItem } from '@/types'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const item = ref<ItemDetail | null>(null)
const carouselRef = ref<any>(null)
const offerDialog = ref(false)
const reportDialog = ref(false)
const reportSubmitting = ref(false)
const reviewsDrawer = ref(false)
const ownerReviews = ref<ReviewItem[]>([])

const reportForm = reactive({
  targetType: 'ITEM' as 'ITEM' | 'USER',
  targetId: 0,
  reasonCategory: '虚假描述/成色夸大',
  description: ''
})

const isOwner = computed(() => Boolean(auth.user && item.value && auth.user.id === item.value.owner.id))

function statusTagType(status: ItemStatus) {
  if (status === 'ON_SHELF') return 'success'
  if (status === 'LOCKED' || status === 'PENDING_REVIEW') return 'warning'
  if (status === 'EXCHANGED') return 'info'
  return 'danger'
}

async function loadDetail() {
  loading.value = true
  try {
    const id = Number(route.params.id)
    const res = await itemApi.detail(id)
    item.value = res.data
  } finally {
    loading.value = false
  }
}

function openExchange() {
  if (!auth.isLoggedIn) {
    ElMessage.warning('请先登录后再发起交换意向')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  offerDialog.value = true
}

async function toggleFavorite() {
  if (!item.value) return
  if (!auth.isLoggedIn) {
    ElMessage.warning('请先登录后收藏')
    router.push('/login')
    return
  }
  if (item.value.favorited) {
    await itemApi.unfavorite(item.value.id)
    item.value.favorited = false
    item.value.favoriteCount = Math.max(0, item.value.favoriteCount - 1)
    ElMessage.success('已取消收藏')
  } else {
    await itemApi.favorite(item.value.id)
    item.value.favorited = true
    item.value.favoriteCount += 1
    ElMessage.success('收藏成功')
  }
}

function openReport(type: 'ITEM' | 'USER', targetId: number) {
  if (!auth.isLoggedIn) {
    ElMessage.warning('请先登录后举报')
    router.push('/login')
    return
  }
  reportForm.targetType = type
  reportForm.targetId = targetId
  reportForm.description = ''
  reportDialog.value = true
}

async function submitReport() {
  if (!reportForm.description.trim()) {
    ElMessage.warning('请填写举报情况说明')
    return
  }
  reportSubmitting.value = true
  try {
    await reportApi.create(reportForm)
    ElMessage.success('举报已提交，可在「个人中心-我的举报」查看处理进度')
    reportDialog.value = false
  } finally {
    reportSubmitting.value = false
  }
}

async function openOwnerReviews() {
  if (!item.value) return
  reviewsDrawer.value = true
  const res = await userApi.getReviews(item.value.owner.id, 1, 20)
  ownerReviews.value = res.data.records
}

onMounted(loadDetail)
</script>

<style scoped>
.detail-grid {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  gap: 22px;
  align-items: start;
}

@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}

.gallery-card {
  padding: 16px;
}

.thumb-strip {
  display: flex;
  gap: 10px;
  margin-top: 10px;
  overflow-x: auto;
}

.thumb-pic {
  width: 72px;
  height: 54px;
  object-fit: cover;
  border-radius: 8px;
  border: 1.5px solid var(--cb-border);
  cursor: pointer;
}

.info-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.info-card {
  padding: 22px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.top-tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.item-title {
  margin: 0;
  font-size: 22px;
  line-height: 1.35;
}

.desired-callout {
  padding: 14px 16px;
  border-radius: 12px;
  background: var(--cb-accent-soft);
  border: 1px solid rgba(217, 119, 6, 0.35);
}

.callout-head {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #b45309;
  font-size: 14px;
  margin-bottom: 6px;
}

.callout-desc {
  margin: 0 0 10px;
  font-size: 14px;
  color: #78350f;
}

.tag-chips,
.own-tags-wrap {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.desc-block h3 {
  margin: 0 0 8px;
  font-size: 15px;
}

.desc-block p {
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: var(--cb-text-secondary);
  white-space: pre-wrap;
}

.action-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  padding-top: 8px;
}

.owner-card {
  padding: 18px 20px;
}

.owner-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.owner-meta {
  flex: 1;
}

.owner-line {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.credit-box {
  text-align: center;
  padding: 6px 14px;
  border-radius: 12px;
  border: 1.5px solid var(--cb-primary);
  background: #f8fafc;
}

.credit-box .score {
  font-size: 20px;
  font-weight: 800;
  line-height: 1.1;
}

.credit-box .lvl {
  font-size: 11px;
  color: var(--cb-text-secondary);
}

.owner-foot {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #f1f5f9;
  display: flex;
  justify-content: space-between;
}

.review-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.review-card {
  padding: 12px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid var(--cb-border);
}

.r-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}

.r-rates {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 12px;
  color: var(--cb-text-secondary);
}

.r-comment {
  margin: 8px 0 0;
  font-size: 13px;
}
</style>
