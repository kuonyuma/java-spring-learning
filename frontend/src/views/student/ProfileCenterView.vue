<template>
  <div class="cb-container profile-page">
    <!-- 顶部个人名片横幅 -->
    <section v-if="auth.user" class="cb-card hero-card">
      <div class="hero-left">
        <el-avatar :size="68" :src="auth.user.avatar || undefined">
          {{ auth.user.nickname.slice(0, 1) }}
        </el-avatar>
        <div>
          <div class="name-line">
            <h1>{{ auth.user.nickname }}</h1>
            <el-tag v-if="auth.user.certStatus === 'VERIFIED'" type="success" effect="dark" round>学号已认证</el-tag>
            <el-tag v-else-if="auth.user.certStatus === 'PENDING'" type="warning" round>认证审核中</el-tag>
            <el-tag v-else type="info" round>{{ auth.user.certStatusLabel }}</el-tag>
          </div>
          <div class="cb-muted">
            学号：{{ auth.user.studentNo }} · {{ auth.user.campus || '主校区' }} · 成功交换 {{ auth.user.completedExchanges }} 次
          </div>
          <div v-if="auth.user.bio" class="bio-txt">{{ auth.user.bio }}</div>
        </div>
      </div>

      <div class="hero-credit">
        <div class="score-num" :style="{ color: auth.user.creditLevel.badgeColor }">{{ auth.user.creditScore }}</div>
        <div class="score-lvl">{{ auth.user.creditLevel.name }}</div>
        <el-button size="small" text type="primary" @click="activeTab = 'credit'">查看流水与权益 →</el-button>
      </div>
    </section>

    <!-- 多标签功能区 -->
    <div class="cb-card tab-card">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <!-- 1. 我的发布 -->
        <el-tab-pane label="我的发布" name="items">
          <div class="tab-toolbar">
            <el-radio-group v-model="myItemStatus" size="small" @change="loadMyItems">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="ON_SHELF">在架</el-radio-button>
              <el-radio-button value="OFF_SHELF">已下架</el-radio-button>
              <el-radio-button value="PENDING_REVIEW">待审核</el-radio-button>
              <el-radio-button value="LOCKED">交换锁定</el-radio-button>
              <el-radio-button value="EXCHANGED">已交换</el-radio-button>
            </el-radio-group>
            <el-button type="primary" size="small" @click="router.push('/publish')">+ 发布新物品</el-button>
          </div>

          <el-table :data="myItems" v-loading="loadingItems" stripe>
            <el-table-column label="物品" min-width="240">
              <template #default="{ row }">
                <div class="table-item-cell" @click="router.push(`/items/${row.id}`)">
                  <img :src="row.coverImage || '/uploads/demo/item-books.svg'" alt="" />
                  <div>
                    <div class="t-title">{{ row.title }}</div>
                    <div class="cb-muted">{{ row.categoryName }} · {{ row.conditionLabel }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="desiredDesc" label="期望换取" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="itemStatusType(row.status)" size="small">{{ row.statusLabel }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="数据" width="120">
              <template #default="{ row }">
                <span class="cb-muted">阅 {{ row.viewCount }} / 藏 {{ row.favoriteCount }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="230" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status !== 'LOCKED' && row.status !== 'EXCHANGED'"
                  size="small"
                  link
                  type="primary"
                  @click="router.push(`/items/${row.id}/edit`)"
                >
                  编辑
                </el-button>
                <el-button
                  v-if="row.status === 'ON_SHELF'"
                  size="small"
                  link
                  type="warning"
                  @click="toggleItemShelf(row, false)"
                >
                  下架
                </el-button>
                <el-button
                  v-if="row.status === 'OFF_SHELF' || row.status === 'REJECTED'"
                  size="small"
                  link
                  type="success"
                  @click="toggleItemShelf(row, true)"
                >
                  重新上架
                </el-button>
                <el-button
                  v-if="row.status !== 'LOCKED'"
                  size="small"
                  link
                  type="danger"
                  @click="removeItem(row)"
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 2. 我的交换 -->
        <el-tab-pane label="我的交换" name="exchanges">
          <div class="tab-toolbar">
            <el-radio-group v-model="exchangeFilter.role" size="small" @change="loadMyOrders">
              <el-radio-button value="ALL">全部参与</el-radio-button>
              <el-radio-button value="INITIATOR">我发起的</el-radio-button>
              <el-radio-button value="RECIPIENT">我收到的</el-radio-button>
            </el-radio-group>

            <el-select
              v-model="exchangeFilter.status"
              clearable
              placeholder="按状态筛选"
              size="small"
              style="width: 150px"
              @change="loadMyOrders"
            >
              <el-option label="意向中" value="PENDING" />
              <el-option label="已接受" value="ACCEPTED" />
              <el-option label="双方确认" value="BOTH_CONFIRMED" />
              <el-option label="待履约" value="AWAITING_MEETUP" />
              <el-option label="已完成" value="COMPLETED" />
              <el-option label="已拒绝" value="REJECTED" />
              <el-option label="已取消" value="CANCELLED" />
              <el-option label="仲裁取消" value="ARBITRATION_CANCELLED" />
            </el-select>
          </div>

          <el-empty v-if="!loadingOrders && myOrders.length === 0" description="暂无交换订单记录" />
          <div v-else class="order-cards" v-loading="loadingOrders">
            <div v-for="o in myOrders" :key="o.id" class="order-row-card" @click="router.push(`/exchanges/${o.id}`)">
              <div class="or-head">
                <div>
                  <strong>{{ o.orderNo }}</strong>
                  <el-tag size="small" :type="o.status === 'COMPLETED' ? 'success' : 'warning'" style="margin-left: 8px">
                    {{ o.statusLabel }}
                  </el-tag>
                  <el-tag v-if="o.disputeFlag" size="small" type="danger" style="margin-left: 6px">纠纷</el-tag>
                </div>
                <span class="cb-muted">更新于 {{ o.updatedAt }}</span>
              </div>

              <div class="or-body">
                <div class="or-item">
                  <img :src="o.offerItem.coverImage || '/uploads/demo/item-books.svg'" alt="" />
                  <div>
                    <div class="cb-muted">发起方：{{ o.initiator.nickname }}</div>
                    <div class="t-title">{{ o.offerItem.title }}</div>
                  </div>
                </div>
                <el-icon color="#0f766e"><Switch /></el-icon>
                <div class="or-item">
                  <img :src="o.targetItem.coverImage || '/uploads/demo/item-books.svg'" alt="" />
                  <div>
                    <div class="cb-muted">接收方：{{ o.recipient.nickname }}</div>
                    <div class="t-title">{{ o.targetItem.title }}</div>
                  </div>
                </div>
                <el-button type="primary" plain size="small">进入协商/履约 →</el-button>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <!-- 3. 我的收藏 -->
        <el-tab-pane label="我的收藏" name="favorites">
          <el-empty v-if="myFavorites.length === 0" description="您还没有收藏任何物品" />
          <div v-else class="cb-item-grid">
            <ItemCard v-for="item in myFavorites" :key="item.id" :item="item" @toggle-favorite="cancelFavorite" />
          </div>
        </el-tab-pane>

        <!-- 4. 信用中心与等级权益（FR-S04 + P2） -->
        <el-tab-pane label="信用中心与流水" name="credit">
          <div v-if="creditOverview" class="credit-grid">
            <div class="credit-summary-box">
              <div class="big-score" :style="{ color: creditOverview.currentLevel.badgeColor }">
                {{ creditOverview.creditScore }}
              </div>
              <div class="lvl-name">{{ creditOverview.currentLevel.name }}</div>
              <p class="cb-muted">{{ creditOverview.currentLevel.description }}</p>
              <div v-if="creditOverview.nextLevel" class="next-tip">
                距离 <strong>{{ creditOverview.nextLevel.name }}</strong> 还需 {{ creditOverview.scoreToNextLevel }} 分
              </div>
              <div v-else class="next-tip">您已达到最高信用等级！</div>
            </div>

            <!-- 信用等级权益说明表（P2） -->
            <div class="levels-box">
              <h4>信用等级权益说明</h4>
              <el-table :data="creditOverview.allLevels" size="small" border>
                <el-table-column label="等级" width="110">
                  <template #default="{ row }">
                    <span class="cb-credit-pill" :style="{ backgroundColor: row.badgeColor }">{{ row.name }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="分数区间" width="110">
                  <template #default="{ row }">
                    {{ row.maxScore ? `${row.minScore} ~ ${row.maxScore}` : `≥ ${row.minScore}` }}
                  </template>
                </el-table-column>
                <el-table-column label="对应权益与规则">
                  <template #default="{ row }">
                    <ul class="priv-list">
                      <li v-for="p in row.privileges" :key="p">{{ p }}</li>
                    </ul>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>

          <h4 style="margin: 22px 0 12px">信用分变动流水</h4>
          <el-table :data="creditLogs" stripe>
            <el-table-column prop="createdAt" label="时间" width="175" />
            <el-table-column prop="changeTypeLabel" label="变动类型" width="120" />
            <el-table-column label="分值变动" width="110">
              <template #default="{ row }">
                <strong :style="{ color: row.delta >= 0 ? '#059669' : '#dc2626' }">
                  {{ row.delta >= 0 ? `+${row.delta}` : row.delta }}
                </strong>
              </template>
            </el-table-column>
            <el-table-column prop="balanceAfter" label="变动后余额" width="110" />
            <el-table-column prop="reason" label="原因说明" />
          </el-table>
        </el-tab-pane>

        <!-- 5. 个人资料、学号实名认证与改密码 -->
        <el-tab-pane label="资料与学号认证" name="settings">
          <el-row :gutter="24">
            <el-col :xs="24" :md="12">
              <h4 class="sub-h">基本资料维护</h4>
              <el-form label-position="top">
                <el-form-item label="头像">
                  <ImageUploader v-model="avatarList" :max-count="1" />
                </el-form-item>
                <el-form-item label="昵称" required>
                  <el-input v-model="profileForm.nickname" />
                </el-form-item>
                <el-form-item label="手机号">
                  <el-input v-model="profileForm.phone" />
                </el-form-item>
                <el-form-item label="联系方式（微信/QQ，交换接受后对对方可见）">
                  <el-input v-model="profileForm.contactInfo" />
                </el-form-item>
                <el-form-item label="所在校区">
                  <el-input v-model="profileForm.campus" />
                </el-form-item>
                <el-form-item label="个人简介">
                  <el-input v-model="profileForm.bio" type="textarea" :rows="2" />
                </el-form-item>
                <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存个人资料</el-button>
              </el-form>
            </el-col>

            <el-col :xs="24" :md="12">
              <h4 class="sub-h">学号实名认证（通过奖励信用分）</h4>
              <el-alert
                v-if="auth.user?.certStatus === 'VERIFIED'"
                type="success"
                show-icon
                :closable="false"
                :title="`已完成实名认证：${auth.user.realName}（${auth.user.college}）`"
              />
              <el-alert
                v-else-if="auth.user?.certStatus === 'PENDING'"
                type="warning"
                show-icon
                :closable="false"
                title="您的学号认证申请正在等待管理员审核，请耐心等待"
              />
              <template v-else>
                <el-alert
                  v-if="auth.user?.certStatus === 'REJECTED'"
                  type="error"
                  show-icon
                  :closable="false"
                  :title="'上次认证未通过：' + (auth.user.certRejectReason || '材料不符')"
                  style="margin-bottom: 12px"
                />
                <el-form label-position="top">
                  <el-form-item label="真实姓名" required>
                    <el-input v-model="certForm.realName" placeholder="请填写校园卡上的真实姓名" />
                  </el-form-item>
                  <el-form-item label="所在院系" required>
                    <el-input v-model="certForm.college" placeholder="例如：计算机科学与技术学院" />
                  </el-form-item>
                  <el-form-item label="上传校园卡/学生证照片" required>
                    <ImageUploader v-model="certImages" :max-count="1" />
                  </el-form-item>
                  <el-button type="primary" :loading="submittingCert" @click="submitCert">提交认证审核</el-button>
                </el-form>
              </template>

              <el-divider />
              <h4 class="sub-h">修改登录密码</h4>
              <el-form label-position="top">
                <el-form-item label="原密码">
                  <el-input v-model="pwdForm.oldPassword" type="password" show-password />
                </el-form-item>
                <el-form-item label="新密码（至少 6 位）">
                  <el-input v-model="pwdForm.newPassword" type="password" show-password />
                </el-form-item>
                <el-button type="warning" plain :loading="savingPwd" @click="changePassword">更新密码</el-button>
              </el-form>
            </el-col>
          </el-row>
        </el-tab-pane>

        <!-- 6. 我的举报 -->
        <el-tab-pane label="我的举报" name="reports">
          <el-table :data="myReports" stripe>
            <el-table-column prop="createdAt" label="提交时间" width="170" />
            <el-table-column prop="targetSummary" label="举报对象" min-width="180" />
            <el-table-column prop="reasonCategory" label="举报分类" width="140" />
            <el-table-column prop="description" label="说明" min-width="200" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'PENDING' ? 'warning' : row.status === 'RESOLVED' ? 'success' : 'info'" size="small">
                  {{ row.statusLabel }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="handleResult" label="平台处理反馈" min-width="200" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { creditApi, exchangeApi, itemApi, reportApi, userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import ItemCard from '@/components/ItemCard.vue'
import ImageUploader from '@/components/ImageUploader.vue'
import type { CreditLogItem, CreditOverview, ExchangeOrder, ItemStatus, ItemSummary, ReportItem } from '@/types'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const activeTab = ref((route.query.tab as string) || 'items')

const myItems = ref<ItemSummary[]>([])
const myItemStatus = ref('')
const loadingItems = ref(false)

const myOrders = ref<ExchangeOrder[]>([])
const loadingOrders = ref(false)
const exchangeFilter = reactive({ role: 'ALL', status: '' })

const myFavorites = ref<ItemSummary[]>([])
const creditOverview = ref<CreditOverview | null>(null)
const creditLogs = ref<CreditLogItem[]>([])
const myReports = ref<ReportItem[]>([])

const avatarList = ref<string[]>([])
const profileForm = reactive({ nickname: '', phone: '', contactInfo: '', campus: '', bio: '' })
const savingProfile = ref(false)

const certImages = ref<string[]>([])
const certForm = reactive({ realName: '', college: '' })
const submittingCert = ref(false)

const pwdForm = reactive({ oldPassword: '', newPassword: '' })
const savingPwd = ref(false)

watch(
  () => route.query.tab,
  (val) => {
    if (typeof val === 'string' && val) {
      activeTab.value = val
      loadTabData(val)
    }
  }
)

function itemStatusType(status: ItemStatus) {
  if (status === 'ON_SHELF') return 'success'
  if (status === 'LOCKED' || status === 'PENDING_REVIEW') return 'warning'
  if (status === 'EXCHANGED') return 'info'
  return 'danger'
}

async function loadMyItems() {
  loadingItems.value = true
  try {
    const res = await itemApi.myItems({ status: myItemStatus.value || null, page: 1, size: 50 })
    myItems.value = res.data.records
  } finally {
    loadingItems.value = false
  }
}

async function toggleItemShelf(row: ItemSummary, onShelf: boolean) {
  await itemApi.toggleShelf(row.id, onShelf)
  ElMessage.success(onShelf ? '已重新上架' : '已下架')
  loadMyItems()
}

async function removeItem(row: ItemSummary) {
  await ElMessageBox.confirm(`确认删除物品《${row.title}》？删除后不可恢复。`, '删除确认', { type: 'warning' })
  await itemApi.remove(row.id)
  ElMessage.success('物品已删除')
  loadMyItems()
}

async function loadMyOrders() {
  loadingOrders.value = true
  try {
    const res = await exchangeApi.myList({
      role: exchangeFilter.role,
      status: exchangeFilter.status || null,
      page: 1,
      size: 50
    })
    myOrders.value = res.data.records
  } finally {
    loadingOrders.value = false
  }
}

async function loadMyFavorites() {
  const res = await itemApi.myFavorites(1, 50)
  myFavorites.value = res.data.records
}

async function cancelFavorite(item: ItemSummary) {
  await itemApi.unfavorite(item.id)
  ElMessage.success('已取消收藏')
  loadMyFavorites()
}

async function loadCredit() {
  const [ov, lg] = await Promise.all([creditApi.overview(), creditApi.logs(1, 50)])
  creditOverview.value = ov.data
  creditLogs.value = lg.data.records
}

async function loadReports() {
  const res = await reportApi.myList(1, 50)
  myReports.value = res.data.records
}

function hydrateProfileForm() {
  if (!auth.user) return
  profileForm.nickname = auth.user.nickname
  profileForm.phone = auth.user.phone || ''
  profileForm.contactInfo = auth.user.contactInfo || ''
  profileForm.campus = auth.user.campus || ''
  profileForm.bio = auth.user.bio || ''
  avatarList.value = auth.user.avatar ? [auth.user.avatar] : []
  certForm.realName = auth.user.realName || ''
  certForm.college = auth.user.college || ''
  certImages.value = auth.user.certImage ? [auth.user.certImage] : []
}

async function saveProfile() {
  savingProfile.value = true
  try {
    await userApi.updateMe({
      nickname: profileForm.nickname,
      avatar: avatarList.value[0] || '',
      phone: profileForm.phone,
      contactInfo: profileForm.contactInfo,
      campus: profileForm.campus,
      bio: profileForm.bio
    })
    await auth.refreshProfile()
    ElMessage.success('个人资料已更新')
  } finally {
    savingProfile.value = false
  }
}

async function submitCert() {
  if (!certForm.realName.trim() || !certForm.college.trim() || !certImages.value[0]) {
    ElMessage.warning('请完整填写姓名、院系并上传校园卡照片')
    return
  }
  submittingCert.value = true
  try {
    await userApi.submitCert({
      realName: certForm.realName,
      college: certForm.college,
      certImage: certImages.value[0]
    })
    await auth.refreshProfile()
    ElMessage.success('学号认证材料已提交，等待管理员审核')
  } finally {
    submittingCert.value = false
  }
}

async function changePassword() {
  if (!pwdForm.oldPassword || pwdForm.newPassword.length < 6) {
    ElMessage.warning('请填写原密码与至少 6 位新密码')
    return
  }
  savingPwd.value = true
  try {
    await userApi.changePassword(pwdForm)
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    ElMessage.success('密码修改成功')
  } finally {
    savingPwd.value = false
  }
}

function onTabChange(tab: string | number) {
  const t = String(tab)
  router.replace({ query: { tab: t } })
  loadTabData(t)
}

function loadTabData(tab: string) {
  if (tab === 'items') loadMyItems()
  else if (tab === 'exchanges') loadMyOrders()
  else if (tab === 'favorites') loadMyFavorites()
  else if (tab === 'credit') loadCredit()
  else if (tab === 'reports') loadReports()
  else if (tab === 'settings') hydrateProfileForm()
}

onMounted(async () => {
  await auth.refreshProfile()
  hydrateProfileForm()
  loadTabData(activeTab.value)
})
</script>

<style scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.hero-card {
  padding: 22px 26px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
}

.hero-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.name-line {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
}

.name-line h1 {
  margin: 0;
  font-size: 22px;
}

.bio-txt {
  margin-top: 6px;
  font-size: 13px;
  color: var(--cb-text-secondary);
}

.hero-credit {
  text-align: center;
  padding: 10px 22px;
  border-radius: 14px;
  background: #f8fafc;
  border: 1px solid var(--cb-border);
}

.score-num {
  font-size: 32px;
  font-weight: 800;
  line-height: 1.1;
}

.score-lvl {
  font-size: 13px;
  font-weight: 700;
  margin: 2px 0;
}

.tab-card {
  padding: 16px 22px 24px;
}

.tab-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.table-item-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.table-item-cell img {
  width: 56px;
  height: 44px;
  object-fit: cover;
  border-radius: 6px;
}

.t-title {
  font-size: 14px;
  font-weight: 600;
}

.order-cards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.order-row-card {
  border: 1px solid var(--cb-border);
  border-radius: 12px;
  padding: 14px 16px;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.order-row-card:hover {
  border-color: var(--cb-primary);
  box-shadow: var(--cb-shadow);
}

.or-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding-bottom: 10px;
  margin-bottom: 10px;
  border-bottom: 1px solid #f1f5f9;
}

.or-body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 14px;
}

.or-item {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
  min-width: 200px;
}

.or-item img {
  width: 60px;
  height: 46px;
  object-fit: cover;
  border-radius: 8px;
}

.credit-grid {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 20px;
}

@media (max-width: 820px) {
  .credit-grid {
    grid-template-columns: 1fr;
  }
}

.credit-summary-box {
  background: var(--cb-primary-soft);
  border: 1px solid rgba(15, 118, 110, 0.25);
  border-radius: 14px;
  padding: 22px;
  text-align: center;
}

.big-score {
  font-size: 46px;
  font-weight: 800;
  line-height: 1.1;
}

.lvl-name {
  font-size: 18px;
  font-weight: 700;
  margin: 6px 0;
}

.next-tip {
  margin-top: 12px;
  font-size: 13px;
  color: var(--cb-primary);
}

.priv-list {
  margin: 0;
  padding-left: 16px;
  font-size: 12px;
  line-height: 1.6;
}

.sub-h {
  margin: 0 0 14px;
  font-size: 15px;
}
</style>
