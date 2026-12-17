<template>
  <article class="item-card cb-card" @click="goDetail">
    <div class="cover-wrap">
      <img :src="item.coverImage || '/uploads/demo/item-books.svg'" :alt="item.title" class="cover-img" loading="lazy" />
      <span class="cond-badge">{{ item.conditionLabel }}</span>
      <span v-if="item.status !== 'ON_SHELF'" class="status-overlay">{{ item.statusLabel }}</span>
      <button
        v-if="showFavorite"
        type="button"
        class="fav-btn"
        :class="{ active: item.favorited }"
        @click.stop="emit('toggle-favorite', item)"
        :title="item.favorited ? '取消收藏' : '收藏物品'"
      >
        <el-icon><StarFilled v-if="item.favorited" /><Star v-else /></el-icon>
      </button>
    </div>

    <div class="card-body">
      <div class="meta-row">
        <span class="cat-chip">{{ item.categoryName }}</span>
        <span class="stats">
          <el-icon><View /></el-icon>{{ item.viewCount }}
          <el-icon style="margin-left: 8px"><Star /></el-icon>{{ item.favoriteCount }}
        </span>
      </div>

      <h3 class="title" :title="item.title">{{ item.title }}</h3>

      <div class="desired-box">
        <span class="desired-label">想换</span>
        <span class="desired-text">{{ item.desiredDesc }}</span>
      </div>

      <div v-if="item.desiredTags.length > 0" class="tag-row">
        <span v-for="t in item.desiredTags.slice(0, 3)" :key="t.id" class="mini-tag"># {{ t.name }}</span>
      </div>

      <div class="owner-row">
        <div class="owner-left">
          <el-avatar :size="24" :src="item.owner.avatar || undefined">
            {{ item.owner.nickname.slice(0, 1) }}
          </el-avatar>
          <span class="owner-name">{{ item.owner.nickname }}</span>
          <el-tag v-if="item.owner.certStatus === 'VERIFIED'" size="small" type="success" effect="plain" round>
            已认证
          </el-tag>
        </div>
        <span class="credit-mini" :style="{ backgroundColor: item.owner.creditLevel.badgeColor }">
          信用 {{ item.owner.creditScore }}
        </span>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { ItemSummary } from '@/types'

const props = withDefaults(
  defineProps<{
    item: ItemSummary
    showFavorite?: boolean
  }>(),
  { showFavorite: true }
)

const emit = defineEmits<{
  (e: 'toggle-favorite', item: ItemSummary): void
}>()

const router = useRouter()

function goDetail() {
  router.push(`/items/${props.item.id}`)
}
</script>

<style scoped>
.item-card {
  overflow: hidden;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.item-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--cb-shadow-hover);
  border-color: rgba(15, 118, 110, 0.35);
}

.cover-wrap {
  position: relative;
  aspect-ratio: 4 / 3;
  background: #f1f5f9;
  overflow: hidden;
}

.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.3s ease;
}

.item-card:hover .cover-img {
  transform: scale(1.03);
}

.cond-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  background: rgba(15, 23, 42, 0.72);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  padding: 3px 9px;
  border-radius: 999px;
  backdrop-filter: blur(4px);
}

.status-overlay {
  position: absolute;
  bottom: 10px;
  left: 10px;
  background: rgba(220, 38, 38, 0.88);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  padding: 3px 9px;
  border-radius: 6px;
}

.fav-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  border: none;
  background: rgba(255, 255, 255, 0.92);
  color: #64748b;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
  transition: all 0.2s;
}

.fav-btn.active {
  color: #f59e0b;
}

.fav-btn:hover {
  transform: scale(1.08);
}

.card-body {
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.meta-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: var(--cb-text-muted);
}

.cat-chip {
  color: var(--cb-primary);
  background: var(--cb-primary-soft);
  padding: 2px 8px;
  border-radius: 6px;
  font-weight: 600;
}

.stats {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

.title {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  line-height: 1.4;
  color: var(--cb-text);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 42px;
}

.desired-box {
  background: var(--cb-accent-soft);
  border: 1px dashed rgba(217, 119, 6, 0.35);
  border-radius: 8px;
  padding: 6px 8px;
  font-size: 12px;
  color: #92400e;
  display: flex;
  align-items: flex-start;
  gap: 6px;
}

.desired-label {
  flex-shrink: 0;
  background: #d97706;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 4px;
}

.desired-text {
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 1.45;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.mini-tag {
  font-size: 11px;
  color: #475569;
  background: #f1f5f9;
  padding: 2px 7px;
  border-radius: 6px;
}

.owner-row {
  margin-top: auto;
  padding-top: 8px;
  border-top: 1px solid #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.owner-left {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.owner-name {
  font-size: 12px;
  font-weight: 600;
  color: var(--cb-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.credit-mini {
  flex-shrink: 0;
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  padding: 2px 7px;
  border-radius: 999px;
}
</style>
