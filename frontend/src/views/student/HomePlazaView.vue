<template>
  <div class="cb-container plaza-page">
    <!-- 首页轮播图（P2） -->
    <section v-if="banners.length > 0" class="banner-section">
      <el-carousel height="260px" :interval="5000" indicator-position="outside">
        <el-carousel-item v-for="b in banners" :key="b.id">
          <div class="banner-slide" @click="handleBannerClick(b)">
            <img :src="b.imageUrl" :alt="b.title" class="banner-img" />
          </div>
        </el-carousel-item>
      </el-carousel>
    </section>

    <!-- 平台公告栏（P2） -->
    <section v-if="announcements.length > 0" class="announcement-bar cb-card" @click="announcementDialog = true">
      <div class="ann-left">
        <el-tag type="warning" effect="dark" size="small" round>平台公告</el-tag>
        <span class="ann-title">{{ announcements[0].title }}</span>
      </div>
      <span class="ann-more">查看全部 ({{ announcements.length }}) →</span>
    </section>

    <!-- 搜索与筛选面板（FR-S08） -->
    <section class="filter-panel cb-card">
      <div class="search-row">
        <el-input
          v-model="query.keyword"
          size="large"
          clearable
          placeholder="搜索物品标题、描述、期望换取物品或标签（例如：机械键盘、考研、羽毛球）"
          prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        >
          <template #append>
            <el-button type="primary" @click="onSearch">搜索</el-button>
          </template>
        </el-input>

        <el-button type="primary" size="large" @click="router.push('/matching')">
          <el-icon><MagicStick /></el-icon>
          双向标签匹配
        </el-button>
      </div>

      <div class="cat-tabs">
        <button
          type="button"
          class="cat-pill"
          :class="{ active: query.categoryId === null }"
          @click="selectCategory(null)"
        >
          全部分类
        </button>
        <button
          v-for="cat in categories"
          :key="cat.id"
          type="button"
          class="cat-pill"
          :class="{ active: query.categoryId === cat.id }"
          @click="selectCategory(cat.id)"
        >
          {{ cat.name }}
        </button>
      </div>

      <div class="sub-filter-row">
        <div class="left-filters">
          <el-select v-model="query.conditionLevel" clearable placeholder="成色筛选" size="default" style="width: 132px" @change="onSearch">
            <el-option label="全新" value="NEW" />
            <el-option label="99新" value="LIKE_NEW" />
            <el-option label="9成新" value="GOOD" />
            <el-option label="8成新" value="FAIR" />
            <el-option label="明显使用痕迹" value="WORN" />
          </el-select>

          <el-select v-model="query.tagId" clearable filterable placeholder="按标签筛选" size="default" style="width: 150px" @change="onSearch">
            <el-option v-for="t in tags" :key="t.id" :label="'# ' + t.name" :value="t.id" />
          </el-select>

          <el-button v-if="hasActiveFilters" text type="primary" @click="resetFilters">重置筛选</el-button>
        </div>

        <!-- P2 排序：最新 / 信用优先 / 热门收藏 -->
        <div class="sort-group">
          <span class="cb-muted">排序：</span>
          <el-radio-group v-model="query.sort" size="small" @change="onSearch">
            <el-radio-button value="latest">最新发布</el-radio-button>
            <el-radio-button value="credit">信用优先</el-radio-button>
            <el-radio-button value="popular">热门收藏</el-radio-button>
          </el-radio-group>
        </div>
      </div>
    </section>

    <!-- 物品广场列表 -->
    <section class="list-section">
      <div class="list-head">
        <h2 class="cb-section-title">
          在架闲置广场
          <span class="count-badge">{{ total }} 件</span>
        </h2>
        <el-button type="primary" plain @click="router.push('/publish')">
          <el-icon><Plus /></el-icon>
          发布我的闲置
        </el-button>
      </div>

      <div v-if="loading" class="cb-item-grid">
        <div v-for="n in 8" :key="n" class="cb-card" style="padding: 14px">
          <el-skeleton :rows="4" animated />
        </div>
      </div>

      <el-empty v-else-if="items.length === 0" description="暂无符合条件的在架物品，换个关键词或分类试试吧">
        <el-button type="primary" @click="resetFilters">查看全部物品</el-button>
      </el-empty>

      <div v-else class="cb-item-grid">
        <ItemCard v-for="item in items" :key="item.id" :item="item" @toggle-favorite="toggleFavorite" />
      </div>

      <div v-if="total > query.size" class="pager-wrap">
        <el-pagination
          v-model:current-page="query.page"
          :page-size="query.size"
          :total="total"
          background
          layout="prev, pager, next, total"
          @current-change="loadItems"
        />
      </div>
    </section>

    <!-- 公告详情弹窗 -->
    <el-dialog v-model="announcementDialog" title="校园易物 · 平台公告" width="600px">
      <div class="ann-list">
        <div v-for="a in announcements" :key="a.id" class="ann-item">
          <div class="ann-item-head">
            <strong>
              <el-tag v-if="a.pinned" type="danger" size="small" style="margin-right: 6px">置顶</el-tag>
              {{ a.title }}
            </strong>
            <span class="cb-muted">{{ a.createdAt }}</span>
          </div>
          <p class="ann-item-body">{{ a.content }}</p>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { itemApi, publicApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import ItemCard from '@/components/ItemCard.vue'
import type { AnnouncementItem, BannerItem, Category, ItemSummary, Tag } from '@/types'

const router = useRouter()
const auth = useAuthStore()

const banners = ref<BannerItem[]>([])
const announcements = ref<AnnouncementItem[]>([])
const categories = ref<Category[]>([])
const tags = ref<Tag[]>([])
const items = ref<ItemSummary[]>([])
const total = ref(0)
const loading = ref(false)
const announcementDialog = ref(false)

const query = reactive({
  categoryId: null as number | null,
  conditionLevel: null as string | null,
  tagId: null as number | null,
  keyword: '',
  sort: 'latest',
  page: 1,
  size: 12
})

const hasActiveFilters = computed(
  () => Boolean(query.categoryId || query.conditionLevel || query.tagId || query.keyword.trim())
)

async function loadMeta() {
  const [bRes, aRes, cRes, tRes] = await Promise.all([
    publicApi.banners(),
    publicApi.announcements(),
    publicApi.categories(),
    publicApi.tags()
  ])
  banners.value = bRes.data
  announcements.value = aRes.data
  categories.value = cRes.data
  tags.value = tRes.data
}

async function loadItems() {
  loading.value = true
  try {
    const res = await itemApi.plaza({
      categoryId: query.categoryId || undefined,
      conditionLevel: query.conditionLevel || undefined,
      tagId: query.tagId || undefined,
      keyword: query.keyword.trim() || undefined,
      sort: query.sort,
      page: query.page,
      size: query.size
    })
    items.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  loadItems()
}

function selectCategory(id: number | null) {
  query.categoryId = id
  onSearch()
}

function resetFilters() {
  query.categoryId = null
  query.conditionLevel = null
  query.tagId = null
  query.keyword = ''
  query.sort = 'latest'
  onSearch()
}

function handleBannerClick(b: BannerItem) {
  if (!b.linkUrl) return
  if (b.linkUrl.startsWith('http')) {
    window.open(b.linkUrl, '_blank')
  } else {
    router.push(b.linkUrl)
  }
}

async function toggleFavorite(item: ItemSummary) {
  if (!auth.isLoggedIn) {
    ElMessage.warning('请先登录后再收藏物品')
    router.push('/login')
    return
  }
  if (item.favorited) {
    await itemApi.unfavorite(item.id)
    item.favorited = false
    item.favoriteCount = Math.max(0, item.favoriteCount - 1)
    ElMessage.success('已取消收藏')
  } else {
    await itemApi.favorite(item.id)
    item.favorited = true
    item.favoriteCount += 1
    ElMessage.success('已加入收藏')
  }
}

onMounted(async () => {
  await Promise.all([loadMeta(), loadItems()])
})
</script>

<style scoped>
.plaza-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.banner-slide {
  width: 100%;
  height: 100%;
  border-radius: 16px;
  overflow: hidden;
  cursor: pointer;
}

.banner-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.announcement-bar {
  padding: 12px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  cursor: pointer;
  background: linear-gradient(90deg, #fffbeb 0%, #ffffff 55%);
}

.ann-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.ann-title {
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ann-more {
  flex-shrink: 0;
  font-size: 13px;
  color: var(--cb-primary);
  font-weight: 600;
}

.filter-panel {
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.search-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.search-row .el-input {
  flex: 1;
  min-width: 240px;
}

.cat-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.cat-pill {
  border: 1px solid var(--cb-border);
  background: #fff;
  color: var(--cb-text-secondary);
  padding: 6px 15px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
}

.cat-pill:hover {
  border-color: var(--cb-primary);
  color: var(--cb-primary);
}

.cat-pill.active {
  background: var(--cb-primary);
  border-color: var(--cb-primary);
  color: #fff;
}

.sub-filter-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding-top: 8px;
  border-top: 1px solid #f1f5f9;
}

.left-filters {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.sort-group {
  display: flex;
  align-items: center;
  gap: 6px;
}

.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.count-badge {
  font-size: 13px;
  font-weight: 600;
  color: var(--cb-primary);
  background: var(--cb-primary-soft);
  padding: 2px 10px;
  border-radius: 999px;
}

.pager-wrap {
  margin-top: 26px;
  display: flex;
  justify-content: center;
}

.ann-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.ann-item {
  padding: 12px 14px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid var(--cb-border);
}

.ann-item-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.ann-item-body {
  margin: 0;
  font-size: 13px;
  line-height: 1.65;
  color: var(--cb-text-secondary);
}
</style>
