<template>
  <div class="cb-container match-page">
    <!-- 双向匹配引擎说明横幅 -->
    <section class="match-hero">
      <div class="hero-left">
        <span class="hero-pill">CORE ALGORITHM · 双向标签匹配引擎</span>
        <h1>智能双向以物换物推荐</h1>
        <p>{{ data?.summaryTip || '系统自动对「我想要的 ∩ 别人有的」与「别人想要的 ∩ 我有的」求交集并给予双向协同加权。' }}</p>

        <div v-if="data && (data.myDesiredTagNames.length || data.myOwnTagNames.length)" class="my-tag-matrix">
          <div class="matrix-line">
            <span class="m-label">我想要的：</span>
            <el-tag v-for="t in data.myDesiredTagNames" :key="'d-' + t" type="warning" effect="dark" size="small" round>
              {{ t }}
            </el-tag>
            <span v-if="!data.myDesiredTagNames.length" class="m-empty">暂未设置</span>
          </div>
          <div class="matrix-line">
            <span class="m-label">我拥有的：</span>
            <el-tag v-for="t in data.myOwnTagNames" :key="'o-' + t" type="success" effect="dark" size="small" round>
              {{ t }}
            </el-tag>
            <span v-if="!data.myOwnTagNames.length" class="m-empty">暂未设置</span>
          </div>
        </div>
      </div>

      <div class="hero-actions">
        <el-button type="warning" size="large" round @click="router.push('/publish')">
          <el-icon><Plus /></el-icon>
          补充期望标签 / 发布物品
        </el-button>
        <el-button size="large" round plain @click="loadRecommendations">刷新推荐</el-button>
      </div>
    </section>

    <div v-if="loading" class="rec-list">
      <div v-for="n in 3" :key="n" class="cb-card" style="padding: 20px">
        <el-skeleton :rows="4" animated />
      </div>
    </div>

    <el-empty
      v-else-if="!data || data.recommendations.length === 0"
      description="暂未找到匹配交集的在架物品，试试扩充期望标签或去物品广场看看吧"
    >
      <el-button type="primary" @click="router.push('/')">前往物品广场</el-button>
    </el-empty>

    <div v-else class="rec-list">
      <article v-for="rec in data.recommendations" :key="rec.item.id" class="rec-card cb-card">
        <div class="rec-cover" @click="router.push(`/items/${rec.item.id}`)">
          <img :src="rec.item.coverImage || '/uploads/demo/item-books.svg'" :alt="rec.item.title" />
          <span v-if="rec.bidirectional" class="bi-badge">双向奔赴</span>
          <span v-else-if="!data.fallbackMode" class="uni-badge">精准命中</span>
        </div>

        <div class="rec-main">
          <div class="rec-top">
            <div>
              <span class="cat-label">{{ rec.item.categoryName }} · {{ rec.item.conditionLabel }}</span>
              <h2 class="rec-title" @click="router.push(`/items/${rec.item.id}`)">{{ rec.item.title }}</h2>
            </div>

            <div class="score-pill">
              <div class="score-val">{{ rec.matchScore }}<span>%</span></div>
              <div class="score-text">契合度</div>
            </div>
          </div>

          <div class="reason-box">
            <el-icon><MagicStick /></el-icon>
            <span>{{ rec.reason }}</span>
          </div>

          <div v-if="rec.forwardMatchedTags.length || rec.reverseMatchedTags.length" class="intersection-row">
            <div v-if="rec.forwardMatchedTags.length" class="inter-group">
              <span class="g-label">我想要 ∩ 对方有：</span>
              <el-tag v-for="t in rec.forwardMatchedTags" :key="t" type="success" size="small" round>{{ t }}</el-tag>
            </div>
            <div v-if="rec.reverseMatchedTags.length" class="inter-group">
              <span class="g-label">对方要 ∩ 我拥有：</span>
              <el-tag v-for="t in rec.reverseMatchedTags" :key="t" type="warning" size="small" round>{{ t }}</el-tag>
            </div>
          </div>

          <div class="rec-footer">
            <div class="owner-mini">
              <el-avatar :size="28" :src="rec.item.owner.avatar || undefined">
                {{ rec.item.owner.nickname.slice(0, 1) }}
              </el-avatar>
              <span>{{ rec.item.owner.nickname }}</span>
              <span class="cb-credit-pill" :style="{ backgroundColor: rec.item.owner.creditLevel.badgeColor }">
                {{ rec.item.owner.creditLevel.name }} {{ rec.item.owner.creditScore }}
              </span>
            </div>

            <div class="btn-group">
              <el-button @click="router.push(`/items/${rec.item.id}`)">查看详情</el-button>
              <el-button type="primary" @click="openQuickOffer(rec)">
                <el-icon><Switch /></el-icon>
                {{ rec.suggestedOfferItemTitle ? `用《${shortTitle(rec.suggestedOfferItemTitle)}》发起交换` : '立即发起交换' }}
              </el-button>
            </div>
          </div>
        </div>
      </article>
    </div>

    <ExchangeOfferDialog
      v-model="offerDialog"
      :target-item="activeTarget"
      :default-offer-item-id="activeOfferId"
      @created="(orderId) => router.push(`/exchanges/${orderId}`)"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { itemApi } from '@/api'
import ExchangeOfferDialog from '@/components/ExchangeOfferDialog.vue'
import type { MatchRecommendationItem, MatchRecommendationResponse } from '@/types'

const router = useRouter()
const loading = ref(true)
const data = ref<MatchRecommendationResponse | null>(null)
const offerDialog = ref(false)
const activeTarget = ref<{ id: number; title: string; coverImage: string; desiredDesc: string } | null>(null)
const activeOfferId = ref<number | null>(null)

async function loadRecommendations() {
  loading.value = true
  try {
    const res = await itemApi.recommendations(15)
    data.value = res.data
  } finally {
    loading.value = false
  }
}

function shortTitle(t: string) {
  return t.length > 10 ? t.slice(0, 10) + '...' : t
}

function openQuickOffer(rec: MatchRecommendationItem) {
  activeTarget.value = {
    id: rec.item.id,
    title: rec.item.title,
    coverImage: rec.item.coverImage,
    desiredDesc: rec.item.desiredDesc
  }
  activeOfferId.value = rec.suggestedOfferItemId
  offerDialog.value = true
}

onMounted(loadRecommendations)
</script>

<style scoped>
.match-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.match-hero {
  background: linear-gradient(135deg, #0f766e 0%, #115e59 55%, #1e3a8a 100%);
  color: #fff;
  border-radius: 18px;
  padding: 28px 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 20px;
}

.hero-left {
  flex: 1;
  min-width: 280px;
}

.hero-pill {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
  background: rgba(255, 255, 255, 0.16);
  padding: 4px 12px;
  border-radius: 999px;
  margin-bottom: 10px;
}

.match-hero h1 {
  margin: 0 0 8px;
  font-size: 26px;
}

.match-hero p {
  margin: 0;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.9);
  line-height: 1.6;
}

.my-tag-matrix {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.matrix-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}

.m-label {
  color: rgba(255, 255, 255, 0.8);
  font-weight: 600;
}

.m-empty {
  color: rgba(255, 255, 255, 0.65);
}

.hero-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.rec-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.rec-card {
  display: grid;
  grid-template-columns: 240px 1fr;
  overflow: hidden;
}

@media (max-width: 780px) {
  .rec-card {
    grid-template-columns: 1fr;
  }
}

.rec-cover {
  position: relative;
  background: #f1f5f9;
  cursor: pointer;
  min-height: 190px;
}

.rec-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.bi-badge,
.uni-badge {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 4px 11px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
}

.bi-badge {
  background: linear-gradient(135deg, #d97706, #ea580c);
  box-shadow: 0 4px 12px rgba(234, 88, 12, 0.35);
}

.uni-badge {
  background: #0f766e;
}

.rec-main {
  padding: 18px 22px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rec-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.cat-label {
  font-size: 12px;
  color: var(--cb-primary);
  font-weight: 600;
}

.rec-title {
  margin: 4px 0 0;
  font-size: 18px;
  cursor: pointer;
}

.rec-title:hover {
  color: var(--cb-primary);
}

.score-pill {
  flex-shrink: 0;
  text-align: center;
  background: var(--cb-primary-soft);
  border: 1.5px solid rgba(15, 118, 110, 0.3);
  border-radius: 12px;
  padding: 6px 14px;
}

.score-val {
  font-size: 22px;
  font-weight: 800;
  color: var(--cb-primary);
  line-height: 1;
}

.score-val span {
  font-size: 12px;
}

.score-text {
  font-size: 11px;
  color: var(--cb-text-secondary);
  margin-top: 2px;
}

.reason-box {
  background: #fffbeb;
  border: 1px solid #fde68a;
  color: #92400e;
  padding: 10px 12px;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.55;
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.intersection-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.inter-group {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.g-label {
  font-size: 12px;
  color: var(--cb-text-secondary);
  font-weight: 600;
}

.rec-footer {
  margin-top: auto;
  padding-top: 10px;
  border-top: 1px solid #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}

.owner-mini {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
}

.btn-group {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
</style>
