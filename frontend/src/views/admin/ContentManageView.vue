<template>
  <div class="cb-card page-card">
    <el-tabs v-model="activeTab" @tab-change="onTabChange">
      <!-- 1. 物品审核与强制下架 -->
      <el-tab-pane label="物品审核与监管" name="items">
        <div class="toolbar">
          <el-input v-model="itemQuery.keyword" clearable placeholder="搜索物品标题 / 发布者昵称 / 学号" style="width: 260px" @keyup.enter="loadItems" />
          <el-select v-model="itemQuery.status" clearable placeholder="物品状态" style="width: 140px" @change="loadItems">
            <el-option label="待审核" value="PENDING_REVIEW" />
            <el-option label="在架" value="ON_SHELF" />
            <el-option label="已下架" value="OFF_SHELF" />
            <el-option label="交换锁定" value="LOCKED" />
            <el-option label="已交换" value="EXCHANGED" />
            <el-option label="审核驳回" value="REJECTED" />
            <el-option label="强制下架" value="FORCE_OFF_SHELF" />
          </el-select>
          <el-button type="primary" @click="loadItems">查询</el-button>
        </div>

        <el-table :data="items" v-loading="loadingItems" stripe>
          <el-table-column label="物品信息" min-width="240">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; gap: 10px">
                <img :src="row.coverImage || '/uploads/demo/item-books.svg'" style="width: 56px; height: 42px; object-fit: cover; border-radius: 6px" />
                <div>
                  <strong>{{ row.title }}</strong>
                  <div class="cb-muted">{{ row.categoryName }} · {{ row.conditionLabel }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="发布者" width="140">
            <template #default="{ row }">
              <div>{{ row.owner.nickname }}</div>
              <div class="cb-muted">信用 {{ row.owner.creditScore }}</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="row.status === 'ON_SHELF' ? 'success' : row.status === 'PENDING_REVIEW' ? 'warning' : 'info'" size="small">
                {{ row.statusLabel }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="auditRemark" label="审核/状态备注" min-width="180" show-overflow-tooltip />
          <el-table-column label="操作" width="240" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 'PENDING_REVIEW'">
                <el-button size="small" type="success" plain @click="auditItem(row, true)">通过上架</el-button>
                <el-button size="small" type="danger" plain @click="auditItem(row, false)">驳回</el-button>
              </template>
              <el-button
                v-if="row.status === 'ON_SHELF' || row.status === 'OFF_SHELF'"
                size="small"
                type="danger"
                plain
                @click="forceOffShelf(row)"
              >
                强制下架
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pager">
          <el-pagination
            v-model:current-page="itemQuery.page"
            :page-size="itemQuery.size"
            :total="itemTotal"
            layout="prev, pager, next, total"
            @current-change="loadItems"
          />
        </div>
      </el-tab-pane>

      <!-- 2. 分类管理 -->
      <el-tab-pane label="分类管理" name="categories">
        <div class="toolbar">
          <el-button type="primary" @click="openCatModal()">+ 新增分类</el-button>
        </div>
        <el-table :data="categories" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="name" label="分类名称" />
          <el-table-column prop="icon" label="图标标识" />
          <el-table-column prop="sortOrder" label="排序值" width="100" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180">
            <template #default="{ row }">
              <el-button size="small" link type="primary" @click="openCatModal(row)">编辑</el-button>
              <el-button size="small" link type="danger" @click="deleteCat(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 3. 标签管理 -->
      <el-tab-pane label="标签库管理" name="tags">
        <div class="toolbar">
          <el-button type="primary" @click="openTagModal()">+ 新增标签</el-button>
        </div>
        <el-table :data="tags" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="name" label="标签名称" />
          <el-table-column prop="sortOrder" label="排序值" width="100" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180">
            <template #default="{ row }">
              <el-button size="small" link type="primary" @click="openTagModal(row)">编辑</el-button>
              <el-button size="small" link type="danger" @click="deleteTag(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 分类弹窗 -->
    <el-dialog v-model="catDialog" :title="catForm.id ? '编辑分类' : '新增分类'" width="420px">
      <el-form label-position="top">
        <el-form-item label="分类名称" required><el-input v-model="catForm.name" /></el-form-item>
        <el-form-item label="图标名（选填）"><el-input v-model="catForm.icon" /></el-form-item>
        <el-form-item label="排序值（越小越靠前）"><el-input-number v-model="catForm.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="启用状态"><el-switch v-model="catForm.enabled" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="catDialog = false">取消</el-button>
        <el-button type="primary" @click="saveCat">保存</el-button>
      </template>
    </el-dialog>

    <!-- 标签弹窗 -->
    <el-dialog v-model="tagDialog" :title="tagForm.id ? '编辑标签' : '新增标签'" width="420px">
      <el-form label-position="top">
        <el-form-item label="标签名称" required><el-input v-model="tagForm.name" /></el-form-item>
        <el-form-item label="关联分类（选填）">
          <el-select v-model="tagForm.categoryId" clearable style="width: 100%">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序值"><el-input-number v-model="tagForm.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="启用状态"><el-switch v-model="tagForm.enabled" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tagDialog = false">取消</el-button>
        <el-button type="primary" @click="saveTag">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import type { Category, ItemSummary, Tag } from '@/types'

const route = useRoute()
const activeTab = ref((route.query.tab as string) || 'items')

const loadingItems = ref(false)
const items = ref<ItemSummary[]>([])
const itemTotal = ref(0)
const itemQuery = reactive({
  keyword: '',
  status: (route.query.status as string) || '',
  page: 1,
  size: 10
})

const categories = ref<Category[]>([])
const tags = ref<Tag[]>([])

const catDialog = ref(false)
const catForm = reactive({ id: null as number | null, name: '', icon: '', sortOrder: 0, enabled: true })

const tagDialog = ref(false)
const tagForm = reactive({ id: null as number | null, name: '', categoryId: null as number | null, sortOrder: 0, enabled: true })

async function loadItems() {
  loadingItems.value = true
  try {
    const res = await adminApi.items({
      keyword: itemQuery.keyword || undefined,
      status: itemQuery.status || undefined,
      page: itemQuery.page,
      size: itemQuery.size
    })
    items.value = res.data.records
    itemTotal.value = res.data.total
  } finally {
    loadingItems.value = false
  }
}

async function auditItem(row: ItemSummary, approved: boolean) {
  let remark = ''
  if (!approved) {
    const { value } = await ElMessageBox.prompt('请填写驳回原因', `驳回物品《${row.title}》`, {
      confirmButtonText: '确认驳回',
      cancelButtonText: '取消'
    })
    remark = value
  }
  await adminApi.auditItem(row.id, { approved, remark })
  ElMessage.success(approved ? '物品审核通过并上架' : '物品已驳回')
  loadItems()
}

async function forceOffShelf(row: ItemSummary) {
  const { value } = await ElMessageBox.prompt('请填写强制下架原因（必填）', `强制下架《${row.title}》`, {
    confirmButtonText: '确认强制下架',
    cancelButtonText: '取消',
    inputValidator: (v) => (v && v.trim() ? true : '请填写下架原因')
  })
  await adminApi.forceOffShelf(row.id, value)
  ElMessage.success('物品已强制下架并通知发布者')
  loadItems()
}

async function loadCategories() {
  const res = await adminApi.categories()
  categories.value = res.data
}

async function loadTags() {
  const res = await adminApi.tags()
  tags.value = res.data
}

function openCatModal(row?: Category) {
  catForm.id = row?.id ?? null
  catForm.name = row?.name ?? ''
  catForm.icon = row?.icon ?? ''
  catForm.sortOrder = row?.sortOrder ?? 0
  catForm.enabled = row?.enabled ?? true
  catDialog.value = true
}

async function saveCat() {
  if (!catForm.name.trim()) return ElMessage.warning('请填写分类名称')
  if (catForm.id) await adminApi.updateCategory(catForm.id, catForm)
  else await adminApi.createCategory(catForm)
  ElMessage.success('分类已保存')
  catDialog.value = false
  loadCategories()
}

async function deleteCat(row: Category) {
  await ElMessageBox.confirm(`确认删除分类「${row.name}」？`, '删除确认', { type: 'warning' })
  await adminApi.deleteCategory(row.id)
  ElMessage.success('已删除')
  loadCategories()
}

function openTagModal(row?: Tag) {
  tagForm.id = row?.id ?? null
  tagForm.name = row?.name ?? ''
  tagForm.categoryId = row?.categoryId ?? null
  tagForm.sortOrder = row?.sortOrder ?? 0
  tagForm.enabled = row?.enabled ?? true
  tagDialog.value = true
}

async function saveTag() {
  if (!tagForm.name.trim()) return ElMessage.warning('请填写标签名称')
  if (tagForm.id) await adminApi.updateTag(tagForm.id, tagForm)
  else await adminApi.createTag(tagForm)
  ElMessage.success('标签已保存')
  tagDialog.value = false
  loadTags()
}

async function deleteTag(row: Tag) {
  await ElMessageBox.confirm(`确认删除标签「${row.name}」？`, '删除确认', { type: 'warning' })
  await adminApi.deleteTag(row.id)
  ElMessage.success('已删除')
  loadTags()
}

function onTabChange(tab: string | number) {
  const t = String(tab)
  if (t === 'items') loadItems()
  else if (t === 'categories') loadCategories()
  else if (t === 'tags') {
    loadCategories()
    loadTags()
  }
}

onMounted(() => {
  loadItems()
  loadCategories()
  loadTags()
})
</script>

<style scoped>
.page-card {
  padding: 20px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
