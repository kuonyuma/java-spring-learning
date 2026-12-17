<template>
  <div class="cb-card page-card">
    <el-tabs v-model="activeTab">
      <!-- 1. 积分与平台规则参数 -->
      <el-tab-pane label="积分与平台规则配置" name="configs">
        <el-table :data="configs" stripe>
          <el-table-column prop="label" label="参数名称" width="200" />
          <el-table-column prop="configKey" label="配置键" width="210" />
          <el-table-column label="当前配置值" min-width="240">
            <template #default="{ row }">
              <el-input v-model="configValues[row.configKey]" size="small" />
            </template>
          </el-table-column>
          <el-table-column prop="description" label="规则说明" min-width="240" />
        </el-table>
        <div style="margin-top: 16px; text-align: right">
          <el-button type="primary" :loading="savingConfig" @click="saveConfigs">保存全部参数配置</el-button>
        </div>
      </el-tab-pane>

      <!-- 2. 首页轮播图管理 -->
      <el-tab-pane label="首页轮播图管理" name="banners">
        <div style="margin-bottom: 14px">
          <el-button type="primary" @click="openBannerModal()">+ 新增轮播图</el-button>
        </div>
        <el-table :data="banners" stripe>
          <el-table-column label="预览图" width="160">
            <template #default="{ row }">
              <img :src="row.imageUrl" style="width: 130px; height: 48px; object-fit: cover; border-radius: 6px" />
            </template>
          </el-table-column>
          <el-table-column prop="title" label="标题" />
          <el-table-column prop="linkUrl" label="跳转链接" width="160" />
          <el-table-column prop="sortOrder" label="排序" width="80" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '展示' : '隐藏' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button size="small" link type="primary" @click="openBannerModal(row)">编辑</el-button>
              <el-button size="small" link type="danger" @click="deleteBanner(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 3. 平台公告管理 -->
      <el-tab-pane label="平台公告管理" name="announcements">
        <div style="margin-bottom: 14px">
          <el-button type="primary" @click="openAnnModal()">+ 发布新公告</el-button>
        </div>
        <el-table :data="announcements" stripe>
          <el-table-column prop="title" label="公告标题" min-width="200" />
          <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
          <el-table-column label="置顶" width="80">
            <template #default="{ row }">
              <el-tag v-if="row.pinned" type="danger" size="small">置顶</el-tag>
              <span v-else class="cb-muted">否</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '发布' : '下线' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button size="small" link type="primary" @click="openAnnModal(row)">编辑</el-button>
              <el-button size="small" link type="danger" @click="deleteAnn(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 轮播图编辑弹窗 -->
    <el-dialog v-model="bannerDialog" :title="bannerForm.id ? '编辑轮播图' : '新增轮播图'" width="480px">
      <el-form label-position="top">
        <el-form-item label="标题" required><el-input v-model="bannerForm.title" /></el-form-item>
        <el-form-item label="副标题"><el-input v-model="bannerForm.subtitle" /></el-form-item>
        <el-form-item label="图片地址（可直接填写路径或上传）" required>
          <el-input v-model="bannerForm.imageUrl" placeholder="/uploads/demo/banner-1.svg" style="margin-bottom: 8px" />
          <ImageUploader v-model="bannerUpload" :max-count="1" @update:model-value="onBannerUpload" />
        </el-form-item>
        <el-form-item label="点击跳转路由（选填）"><el-input v-model="bannerForm.linkUrl" placeholder="/matching" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="排序"><el-input-number v-model="bannerForm.sortOrder" :min="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="启用"><el-switch v-model="bannerForm.enabled" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="bannerDialog = false">取消</el-button>
        <el-button type="primary" @click="saveBanner">保存</el-button>
      </template>
    </el-dialog>

    <!-- 公告编辑弹窗 -->
    <el-dialog v-model="annDialog" :title="annForm.id ? '编辑公告' : '发布新公告'" width="520px">
      <el-form label-position="top">
        <el-form-item label="公告标题" required><el-input v-model="annForm.title" /></el-form-item>
        <el-form-item label="公告正文" required><el-input v-model="annForm.content" type="textarea" :rows="4" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="置顶展示"><el-switch v-model="annForm.pinned" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="发布状态"><el-switch v-model="annForm.enabled" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="annDialog = false">取消</el-button>
        <el-button type="primary" @click="saveAnn">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import ImageUploader from '@/components/ImageUploader.vue'
import type { AnnouncementItem, BannerItem, SystemConfigItem } from '@/types'

const activeTab = ref('configs')
const configs = ref<SystemConfigItem[]>([])
const configValues = reactive<Record<string, string>>({})
const savingConfig = ref(false)

const banners = ref<BannerItem[]>([])
const bannerDialog = ref(false)
const bannerUpload = ref<string[]>([])
const bannerForm = reactive({ id: null as number | null, title: '', subtitle: '', imageUrl: '', linkUrl: '', sortOrder: 0, enabled: true })

const announcements = ref<AnnouncementItem[]>([])
const annDialog = ref(false)
const annForm = reactive({ id: null as number | null, title: '', content: '', pinned: false, enabled: true })

async function loadAll() {
  const [cRes, bRes, aRes] = await Promise.all([adminApi.configs(), adminApi.banners(), adminApi.announcements()])
  configs.value = cRes.data
  cRes.data.forEach((item) => {
    configValues[item.configKey] = item.configValue
  })
  banners.value = bRes.data
  announcements.value = aRes.data
}

async function saveConfigs() {
  savingConfig.value = true
  try {
    await adminApi.updateConfigs({ ...configValues })
    ElMessage.success('系统参数已保存并实时生效')
    loadAll()
  } finally {
    savingConfig.value = false
  }
}

function openBannerModal(row?: BannerItem) {
  bannerForm.id = row?.id ?? null
  bannerForm.title = row?.title ?? ''
  bannerForm.subtitle = row?.subtitle ?? ''
  bannerForm.imageUrl = row?.imageUrl ?? ''
  bannerForm.linkUrl = row?.linkUrl ?? ''
  bannerForm.sortOrder = row?.sortOrder ?? 0
  bannerForm.enabled = row?.enabled ?? true
  bannerUpload.value = row?.imageUrl ? [row.imageUrl] : []
  bannerDialog.value = true
}

function onBannerUpload(urls: string[]) {
  if (urls[0]) bannerForm.imageUrl = urls[0]
}

async function saveBanner() {
  if (!bannerForm.title.trim() || !bannerForm.imageUrl.trim()) return ElMessage.warning('请填写标题与图片地址')
  if (bannerForm.id) await adminApi.updateBanner(bannerForm.id, bannerForm)
  else await adminApi.createBanner(bannerForm)
  ElMessage.success('轮播图已保存')
  bannerDialog.value = false
  loadAll()
}

async function deleteBanner(row: BannerItem) {
  await ElMessageBox.confirm(`确认删除轮播图「${row.title}」？`, '删除确认', { type: 'warning' })
  await adminApi.deleteBanner(row.id)
  ElMessage.success('已删除')
  loadAll()
}

function openAnnModal(row?: AnnouncementItem) {
  annForm.id = row?.id ?? null
  annForm.title = row?.title ?? ''
  annForm.content = row?.content ?? ''
  annForm.pinned = row?.pinned ?? false
  annForm.enabled = row?.enabled ?? true
  annDialog.value = true
}

async function saveAnn() {
  if (!annForm.title.trim() || !annForm.content.trim()) return ElMessage.warning('请填写标题与正文')
  if (annForm.id) await adminApi.updateAnnouncement(annForm.id, annForm)
  else await adminApi.createAnnouncement(annForm)
  ElMessage.success('公告已保存')
  annDialog.value = false
  loadAll()
}

async function deleteAnn(row: AnnouncementItem) {
  await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '删除确认', { type: 'warning' })
  await adminApi.deleteAnnouncement(row.id)
  ElMessage.success('已删除')
  loadAll()
}

onMounted(loadAll)
</script>

<style scoped>
.page-card {
  padding: 20px;
}
</style>
