<template>
  <div class="cb-card page-card">
    <div class="toolbar">
      <el-input v-model="query.keyword" clearable placeholder="搜索学号 / 昵称 / 真实姓名 / 手机号" style="width: 260px" @keyup.enter="onSearch" />
      <el-select v-model="query.status" clearable placeholder="账号状态" style="width: 130px" @change="onSearch">
        <el-option label="正常启用" value="ACTIVE" />
        <el-option label="已禁用" value="DISABLED" />
      </el-select>
      <el-select v-model="query.certStatus" clearable placeholder="认证状态" style="width: 140px" @change="onSearch">
        <el-option label="待审核" value="PENDING" />
        <el-option label="已认证" value="VERIFIED" />
        <el-option label="未认证" value="UNVERIFIED" />
        <el-option label="已驳回" value="REJECTED" />
      </el-select>
      <el-button type="primary" @click="onSearch">查询</el-button>
    </div>

    <el-table :data="users" v-loading="loading" stripe>
      <el-table-column prop="studentNo" label="学号/账号" width="120" />
      <el-table-column label="用户" min-width="160">
        <template #default="{ row }">
          <div style="display: flex; align-items: center; gap: 8px">
            <el-avatar :size="30" :src="row.avatar || undefined">{{ row.nickname.slice(0, 1) }}</el-avatar>
            <div>
              <strong>{{ row.nickname }}</strong>
              <div class="cb-muted">{{ row.campus || '主校区' }} · {{ row.role }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="学号认证" width="130">
        <template #default="{ row }">
          <el-tag :type="row.certStatus === 'VERIFIED' ? 'success' : row.certStatus === 'PENDING' ? 'warning' : 'info'" size="small">
            {{ row.certStatusLabel }}
          </el-tag>
          <div v-if="row.realName" class="cb-muted">{{ row.realName }}</div>
        </template>
      </el-table-column>
      <el-table-column label="信用分" width="140">
        <template #default="{ row }">
          <span class="cb-credit-pill" :style="{ backgroundColor: row.creditLevel.badgeColor }">
            {{ row.creditScore }} · {{ row.creditLevel.name }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="completedExchanges" label="完成交换" width="90" />
      <el-table-column label="账号状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'danger'" size="small">
            {{ row.status === 'ACTIVE' ? '正常' : '已禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" width="165" />
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.certStatus === 'PENDING'" size="small" type="warning" plain @click="openCertDialog(row)">
            审核认证
          </el-button>
          <el-button size="small" type="primary" plain @click="openCreditDialog(row)">调整信用分</el-button>
          <el-button
            v-if="row.role !== 'ADMIN'"
            size="small"
            :type="row.status === 'ACTIVE' ? 'danger' : 'success'"
            plain
            @click="toggleStatus(row)"
          >
            {{ row.status === 'ACTIVE' ? '禁用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="load"
      />
    </div>

    <!-- 学号认证审核弹窗 -->
    <el-dialog v-model="certDialog" title="学号实名认证审核" width="500px">
      <div v-if="activeUser" class="cert-preview">
        <p><strong>学号：</strong>{{ activeUser.studentNo }} | <strong>昵称：</strong>{{ activeUser.nickname }}</p>
        <p><strong>申报真实姓名：</strong>{{ activeUser.realName }}</p>
        <p><strong>申报所在院系：</strong>{{ activeUser.college }}</p>
        <el-image
          v-if="activeUser.certImage"
          :src="activeUser.certImage"
          :preview-src-list="[activeUser.certImage]"
          style="width: 100%; height: 220px; border-radius: 10px; border: 1px solid #e2e8f0"
          fit="contain"
        />
        <el-input
          v-model="certRejectReason"
          style="margin-top: 12px"
          placeholder="若驳回，请填写驳回原因"
        />
      </div>
      <template #footer>
        <el-button type="danger" plain @click="doAuditCert(false)">驳回认证</el-button>
        <el-button type="primary" @click="doAuditCert(true)">审核通过（自动加信用分）</el-button>
      </template>
    </el-dialog>

    <!-- 手动调整信用分弹窗 -->
    <el-dialog v-model="creditDialog" title="手动调整用户信用分" width="440px">
      <el-form label-position="top">
        <el-form-item :label="`目标用户：${activeUser?.nickname}（当前 ${activeUser?.creditScore} 分）`">
          <el-input-number v-model="creditForm.delta" :min="-100" :max="100" />
          <span class="cb-muted" style="margin-left: 10px">正数为加分，负数为扣分</span>
        </el-form-item>
        <el-form-item label="调整原因（将写入信用流水并通知用户）" required>
          <el-input v-model="creditForm.reason" type="textarea" :rows="3" placeholder="例如：校园公益置换活动加分 / 核实恶意爽约扣分" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="creditDialog = false">取消</el-button>
        <el-button type="primary" @click="doAdjustCredit">确认调整</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import type { UserProfile } from '@/types'

const route = useRoute()
const loading = ref(false)
const users = ref<UserProfile[]>([])
const total = ref(0)

const query = reactive({
  keyword: '',
  status: '',
  certStatus: (route.query.certStatus as string) || '',
  page: 1,
  size: 10
})

const activeUser = ref<UserProfile | null>(null)
const certDialog = ref(false)
const certRejectReason = ref('')
const creditDialog = ref(false)
const creditForm = reactive({ delta: 5, reason: '' })

async function load() {
  loading.value = true
  try {
    const res = await adminApi.users({
      keyword: query.keyword || undefined,
      status: query.status || undefined,
      certStatus: query.certStatus || undefined,
      page: query.page,
      size: query.size
    })
    users.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  load()
}

async function toggleStatus(row: UserProfile) {
  const disabling = row.status === 'ACTIVE'
  let reason = ''
  if (disabling) {
    const { value } = await ElMessageBox.prompt('请输入禁用原因', `禁用账号 ${row.nickname}`, {
      confirmButtonText: '确认禁用',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：多次发布违规信息'
    })
    reason = value
  }
  await adminApi.updateUserStatus(row.id, {
    status: disabling ? 'DISABLED' : 'ACTIVE',
    reason
  })
  ElMessage.success(disabling ? '账号已禁用并立即失效其登录令牌' : '账号已恢复启用')
  load()
}

function openCertDialog(row: UserProfile) {
  activeUser.value = row
  certRejectReason.value = ''
  certDialog.value = true
}

async function doAuditCert(approved: boolean) {
  if (!activeUser.value) return
  await adminApi.auditCert(activeUser.value.id, {
    approved,
    rejectReason: certRejectReason.value
  })
  ElMessage.success(approved ? '学号认证审核通过！' : '已驳回认证申请')
  certDialog.value = false
  load()
}

function openCreditDialog(row: UserProfile) {
  activeUser.value = row
  creditForm.delta = 5
  creditForm.reason = ''
  creditDialog.value = true
}

async function doAdjustCredit() {
  if (!activeUser.value || !creditForm.reason.trim()) {
    ElMessage.warning('请填写信用分调整原因')
    return
  }
  await adminApi.adjustCredit(activeUser.value.id, creditForm)
  ElMessage.success('信用分已更新并写入流水')
  creditDialog.value = false
  load()
}

onMounted(load)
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
