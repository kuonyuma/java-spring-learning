<template>
  <div class="cb-card page-card">
    <el-tabs v-model="activeTab" @tab-change="onTabChange">
      <!-- 1. 举报受理与处置 -->
      <el-tab-pane label="违规举报受理" name="reports">
        <div class="toolbar">
          <el-select v-model="reportQuery.status" clearable placeholder="处理状态" style="width: 140px" @change="loadReports">
            <el-option label="待处理" value="PENDING" />
            <el-option label="已处置" value="RESOLVED" />
            <el-option label="已驳回" value="DISMISSED" />
          </el-select>
          <el-select v-model="reportQuery.targetType" clearable placeholder="举报对象" style="width: 140px" @change="loadReports">
            <el-option label="物品" value="ITEM" />
            <el-option label="用户" value="USER" />
            <el-option label="评价" value="REVIEW" />
          </el-select>
          <el-button type="primary" @click="loadReports">查询</el-button>
        </div>

        <el-table :data="reports" v-loading="loadingReports" stripe>
          <el-table-column prop="id" label="编号" width="70" />
          <el-table-column label="举报人" width="135">
            <template #default="{ row }">
              <div>{{ row.reporterNickname }}</div>
              <div class="cb-muted">{{ row.reporterStudentNo }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="targetSummary" label="举报对象" min-width="180" />
          <el-table-column prop="reasonCategory" label="违规分类" width="140" />
          <el-table-column prop="description" label="举报详情" min-width="200" show-overflow-tooltip />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 'PENDING' ? 'danger' : row.status === 'RESOLVED' ? 'success' : 'info'" size="small">
                {{ row.statusLabel }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="handleResult" label="处置反馈" min-width="160" show-overflow-tooltip />
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'PENDING'" size="small" type="primary" @click="openHandleDialog(row)">
                受理处置
              </el-button>
              <span v-else class="cb-muted">已完结</span>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 2. 评价审核与屏蔽 -->
      <el-tab-pane label="互评内容审核" name="reviews">
        <div class="toolbar">
          <el-input v-model="reviewQuery.keyword" clearable placeholder="搜索评价内容 / 评价人 / 被评人" style="width: 260px" @keyup.enter="loadReviews" />
          <el-select v-model="reviewQuery.status" clearable placeholder="展示状态" style="width: 140px" @change="loadReviews">
            <el-option label="正常展示" value="VISIBLE" />
            <el-option label="已屏蔽" value="HIDDEN" />
          </el-select>
          <el-button type="primary" @click="loadReviews">查询</el-button>
        </div>

        <el-table :data="reviews" v-loading="loadingReviews" stripe>
          <el-table-column prop="orderId" label="订单ID" width="80" />
          <el-table-column label="评价人 → 被评人" width="180">
            <template #default="{ row }">{{ row.reviewerNickname }} → {{ row.revieweeNickname }}</template>
          </el-table-column>
          <el-table-column label="评分" width="145">
            <template #default="{ row }">综合 {{ row.rating }}星 / 成色 {{ row.conditionMatch }}星</template>
          </el-table-column>
          <el-table-column prop="comment" label="评价内容" min-width="220" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 'VISIBLE' ? 'success' : 'danger'" size="small">{{ row.statusLabel }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="auditRemark" label="审核备注" min-width="140" />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button
                size="small"
                :type="row.status === 'VISIBLE' ? 'danger' : 'success'"
                plain
                @click="toggleReview(row)"
              >
                {{ row.status === 'VISIBLE' ? '屏蔽违规评价' : '恢复展示' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 举报受理处置弹窗 -->
    <el-dialog v-model="handleDialog" title="违规举报受理与处置" width="500px">
      <div v-if="activeReport" style="margin-bottom: 14px; padding: 10px 12px; background: #f8fafc; border-radius: 8px; font-size: 13px">
        <div><strong>对象：</strong>{{ activeReport.targetSummary }}</div>
        <div><strong>说明：</strong>{{ activeReport.description }}</div>
      </div>

      <el-form label-position="top">
        <el-form-item label="处理结果" required>
          <el-radio-group v-model="handleForm.status">
            <el-radio value="RESOLVED">举报属实 · 确认处置</el-radio>
            <el-radio value="DISMISSED">证据不足 · 驳回举报</el-radio>
          </el-radio-group>
        </el-form-item>

        <template v-if="handleForm.status === 'RESOLVED'">
          <el-form-item label="联动处置动作">
            <el-select v-model="handleForm.handleAction" style="width: 100%">
              <el-option label="仅警告反馈（不改变状态）" value="NONE" />
              <el-option v-if="activeReport?.targetType === 'ITEM'" label="强制下架该违规物品" value="FORCE_OFF_SHELF" />
              <el-option v-if="activeReport?.targetType === 'USER'" label="禁用该违规用户账号" value="DISABLE_USER" />
              <el-option v-if="activeReport?.targetType === 'REVIEW'" label="屏蔽该违规评价" value="HIDE_REVIEW" />
            </el-select>
          </el-form-item>
          <el-form-item label="同步扣除被举报方信用分（0 表示不扣分）">
            <el-input-number v-model="handleForm.creditPenalty" :min="0" :max="100" />
          </el-form-item>
        </template>

        <el-form-item label="处置结果反馈（将站内信通知举报人）" required>
          <el-input v-model="handleForm.handleResult" type="textarea" :rows="3" placeholder="请说明核实情况与处理结果" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleDialog = false">取消</el-button>
        <el-button type="primary" @click="doHandleReport">提交处理结果</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import type { ReportItem, ReviewItem } from '@/types'

const route = useRoute()
const activeTab = ref((route.query.tab as string) || 'reports')

const loadingReports = ref(false)
const reports = ref<ReportItem[]>([])
const reportQuery = reactive({ status: '', targetType: '', page: 1, size: 20 })

const loadingReviews = ref(false)
const reviews = ref<ReviewItem[]>([])
const reviewQuery = reactive({ keyword: '', status: '', page: 1, size: 20 })

const handleDialog = ref(false)
const activeReport = ref<ReportItem | null>(null)
const handleForm = reactive({
  status: 'RESOLVED' as 'RESOLVED' | 'DISMISSED',
  handleAction: 'NONE',
  creditPenalty: 5,
  handleResult: ''
})

async function loadReports() {
  loadingReports.value = true
  try {
    const res = await adminApi.reports({
      status: reportQuery.status || undefined,
      targetType: reportQuery.targetType || undefined,
      page: reportQuery.page,
      size: reportQuery.size
    })
    reports.value = res.data.records
  } finally {
    loadingReports.value = false
  }
}

async function loadReviews() {
  loadingReviews.value = true
  try {
    const res = await adminApi.reviews({
      keyword: reviewQuery.keyword || undefined,
      status: reviewQuery.status || undefined,
      page: reviewQuery.page,
      size: reviewQuery.size
    })
    reviews.value = res.data.records
  } finally {
    loadingReviews.value = false
  }
}

function openHandleDialog(row: ReportItem) {
  activeReport.value = row
  handleForm.status = 'RESOLVED'
  handleForm.handleAction = row.targetType === 'ITEM' ? 'FORCE_OFF_SHELF' : 'NONE'
  handleForm.creditPenalty = 5
  handleForm.handleResult = ''
  handleDialog.value = true
}

async function doHandleReport() {
  if (!activeReport.value || !handleForm.handleResult.trim()) {
    ElMessage.warning('请填写处置结果反馈')
    return
  }
  await adminApi.handleReport(activeReport.value.id, handleForm)
  ElMessage.success('举报处置完成，已通知举报人')
  handleDialog.value = false
  loadReports()
}

async function toggleReview(row: ReviewItem) {
  const hiding = row.status === 'VISIBLE'
  let remark = ''
  if (hiding) {
    const { value } = await ElMessageBox.prompt('请输入屏蔽原因', '屏蔽违规评价', {
      confirmButtonText: '确认屏蔽',
      cancelButtonText: '取消'
    })
    remark = value
  }
  await adminApi.auditReview(row.id, { status: hiding ? 'HIDDEN' : 'VISIBLE', auditRemark: remark })
  ElMessage.success(hiding ? '评价已屏蔽' : '评价已恢复展示')
  loadReviews()
}

function onTabChange(tab: string | number) {
  if (String(tab) === 'reports') loadReports()
  else loadReviews()
}

onMounted(() => {
  loadReports()
  loadReviews()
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
</style>
