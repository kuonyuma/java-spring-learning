<template>
  <div class="cb-container exchange-page">
    <div style="margin-bottom: 12px; display: flex; justify-content: space-between; align-items: center">
      <el-button text @click="router.push('/profile?tab=exchanges')">
        <el-icon><ArrowLeft /></el-icon>
        返回我的交换
      </el-button>
      <el-button text @click="loadDetail">
        <el-icon><Refresh /></el-icon>
        刷新状态
      </el-button>
    </div>

    <div v-if="loading" class="cb-card" style="padding: 28px">
      <el-skeleton :rows="8" animated />
    </div>

    <template v-else-if="detail">
      <!-- 顶部订单状态与 5 阶段进度条 -->
      <section class="cb-card header-card">
        <div class="order-top">
          <div>
            <span class="order-no">交换单号：{{ order.orderNo }}</span>
            <el-tag :type="statusTagType(order.status)" effect="dark" style="margin-left: 10px">
              {{ order.statusLabel }}
            </el-tag>
            <el-tag v-if="order.disputeFlag" type="danger" effect="plain" style="margin-left: 8px">
              纠纷仲裁中/已仲裁
            </el-tag>
          </div>
          <span class="cb-muted">创建时间：{{ order.createdAt }}</span>
        </div>

        <el-steps
          v-if="!isClosedAbnormal"
          :active="stepIndex"
          finish-status="success"
          align-center
          style="margin-top: 20px"
        >
          <el-step title="意向中" description="发起并协商" />
          <el-step title="已接受" description="锁定双方物品" />
          <el-step title="双方确认" description="达成交换条款" />
          <el-step title="待履约" description="约定时间地点核销" />
          <el-step title="已完成" description="互评结算信用分" />
        </el-steps>

        <el-alert
          v-else
          style="margin-top: 14px"
          :title="`订单已终止（${order.statusLabel}）`"
          :description="order.arbitrationResult || order.cancelReason || '该交换流程已结束'"
          type="warning"
          show-icon
          :closable="false"
        />

        <el-alert
          v-if="order.disputeFlag && order.status !== 'ARBITRATION_CANCELLED'"
          style="margin-top: 12px"
          type="error"
          :closable="false"
          show-icon
          title="订单已提交纠纷仲裁申请，等待平台管理员介入裁决"
          :description="'争议原因：' + order.disputeReason"
        />
      </section>

      <!-- 双物品对比卡片 -->
      <section class="items-compare">
        <div class="cb-card side-card">
          <div class="side-badge initiator">
            发起方：{{ order.initiator.nickname }}
            <span v-if="detail.myRole === 'INITIATOR'">（我）</span>
          </div>
          <div class="side-item" @click="router.push(`/items/${order.offerItem.id}`)">
            <img :src="order.offerItem.coverImage || '/uploads/demo/item-books.svg'" alt="" />
            <div>
              <div class="it-name">{{ order.offerItem.title }}</div>
              <div class="cb-muted">{{ order.offerItem.categoryName }} · {{ order.offerItem.conditionLabel }}</div>
              <el-tag size="small" effect="plain" style="margin-top: 6px">物品状态：{{ order.offerItem.status }}</el-tag>
            </div>
          </div>
          <div class="side-foot">
            <span class="cb-credit-pill" :style="{ backgroundColor: order.initiator.creditLevel.badgeColor }">
              信用 {{ order.initiator.creditScore }}
            </span>
            <span v-if="detail.initiatorContact" class="contact-txt">联系：{{ detail.initiatorContact }}</span>
            <span v-else class="cb-muted">接受意向后解锁联系方式</span>
          </div>
        </div>

        <div class="swap-icon-box">
          <el-icon :size="28" color="#0f766e"><Switch /></el-icon>
        </div>

        <div class="cb-card side-card">
          <div class="side-badge recipient">
            接收方：{{ order.recipient.nickname }}
            <span v-if="detail.myRole === 'RECIPIENT'">（我）</span>
          </div>
          <div class="side-item" @click="router.push(`/items/${order.targetItem.id}`)">
            <img :src="order.targetItem.coverImage || '/uploads/demo/item-books.svg'" alt="" />
            <div>
              <div class="it-name">{{ order.targetItem.title }}</div>
              <div class="cb-muted">{{ order.targetItem.categoryName }} · {{ order.targetItem.conditionLabel }}</div>
              <el-tag size="small" effect="plain" style="margin-top: 6px">物品状态：{{ order.targetItem.status }}</el-tag>
            </div>
          </div>
          <div class="side-foot">
            <span class="cb-credit-pill" :style="{ backgroundColor: order.recipient.creditLevel.badgeColor }">
              信用 {{ order.recipient.creditScore }}
            </span>
            <span v-if="detail.recipientContact" class="contact-txt">联系：{{ detail.recipientContact }}</span>
            <span v-else class="cb-muted">接受意向后解锁联系方式</span>
          </div>
        </div>
      </section>

      <!-- 主内容两列：左侧当前步骤操作台 + 互评，右侧协商留言 -->
      <section class="work-grid">
        <div class="left-col">
          <!-- 状态操作台 -->
          <div class="cb-card action-panel">
            <h3>当前阶段操作指引</h3>

            <!-- 1. PENDING -->
            <template v-if="order.status === 'PENDING'">
              <p v-if="detail.myRole === 'RECIPIENT'" class="guide-text">
                对方发起了交换意向，您可以在右侧先留言沟通成色与见面时间，确认无误后点击「接受意向」（系统将自动锁定双方物品）。
              </p>
              <p v-else class="guide-text">
                交换意向已送达对方，等待对方回复或接受。您可以在右侧补充留言说明，或随时撤销该意向。
              </p>
              <div class="btn-row">
                <template v-if="detail.myRole === 'RECIPIENT'">
                  <el-button type="primary" size="large" :loading="acting" @click="doAccept">接受交换意向</el-button>
                  <el-button type="danger" plain size="large" :loading="acting" @click="doReject">拒绝意向</el-button>
                </template>
                <el-button v-else type="warning" plain size="large" :loading="acting" @click="doCancel">撤销意向</el-button>
              </div>
            </template>

            <!-- 2. ACCEPTED -->
            <template v-else-if="order.status === 'ACCEPTED'">
              <p class="guide-text">
                交换意向已接受，双方物品均已锁定防重复交换。请确认交换细节无误后各自点击「确认交换条款」，双方均确认后进入线下履约约定。
              </p>
              <div class="confirm-status">
                <el-tag :type="order.initiatorConfirmed ? 'success' : 'info'" size="large">
                  发起方：{{ order.initiatorConfirmed ? '已确认条款' : '待确认' }}
                </el-tag>
                <el-tag :type="order.recipientConfirmed ? 'success' : 'info'" size="large">
                  接收方：{{ order.recipientConfirmed ? '已确认条款' : '待确认' }}
                </el-tag>
              </div>
              <div class="btn-row">
                <el-button
                  v-if="(detail.myRole === 'INITIATOR' && !order.initiatorConfirmed) || (detail.myRole === 'RECIPIENT' && !order.recipientConfirmed)"
                  type="primary"
                  size="large"
                  :loading="acting"
                  @click="doConfirmTerms"
                >
                  确认交换条款
                </el-button>
                <el-button plain size="large" :loading="acting" @click="doCancel">取消交换并释放物品</el-button>
                <el-button text type="danger" @click="disputeDialog = true">申请纠纷仲裁</el-button>
              </div>
            </template>

            <!-- 3. BOTH_CONFIRMED -->
            <template v-else-if="order.status === 'BOTH_CONFIRMED'">
              <p class="guide-text">
                双方均已确认交换条款！请约定校园公共区域（如图书馆大厅、食堂广场）的线下见面时间与地点，提交后系统将生成 6 位线下核销码。
              </p>
              <el-form label-position="top">
                <el-form-item label="约定见面时间" required>
                  <el-date-picker
                    v-model="meetupForm.meetupTime"
                    type="datetime"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    placeholder="选择见面日期与时间"
                    style="width: 100%"
                  />
                </el-form-item>
                <el-form-item label="约定见面地点" required>
                  <el-input v-model="meetupForm.meetupLocation" placeholder="例如：东校区图书馆一楼大厅东侧" />
                </el-form-item>
                <el-form-item label="补充备注（选填）">
                  <el-input v-model="meetupForm.meetupNote" placeholder="例如：请带上原装充电线，当面核验" />
                </el-form-item>
              </el-form>
              <div class="btn-row">
                <el-button type="primary" size="large" :loading="acting" @click="doScheduleMeetup">
                  确认时间地点并生成核销码
                </el-button>
                <el-button text type="danger" @click="disputeDialog = true">申请纠纷仲裁</el-button>
              </div>
            </template>

            <!-- 4. AWAITING_MEETUP -->
            <template v-else-if="order.status === 'AWAITING_MEETUP'">
              <div class="meetup-info-box">
                <div><strong>约定时间：</strong>{{ order.meetupTime }}</div>
                <div><strong>约定地点：</strong>{{ order.meetupLocation }}</div>
                <div v-if="order.meetupNote"><strong>履约备注：</strong>{{ order.meetupNote }}</div>
              </div>

              <!-- 接收方视角：展示 6 位核销码 + 核验后确认完成 -->
              <div v-if="detail.myRole === 'RECIPIENT'" class="verify-box">
                <div class="code-panel">
                  <div class="code-label">您的 6 位线下核销码（见面当面出示给对方）</div>
                  <div class="code-digits">{{ order.verifyCode }}</div>
                  <div class="cb-muted">
                    {{ order.codeVerified ? '对方已完成核销码验证！请确认收到交换物品后点击下方完成按钮。' : '等待发起方线下见面输入此核销码进行验证。' }}
                  </div>
                </div>
                <div class="btn-row" style="margin-top: 14px">
                  <el-button
                    type="primary"
                    size="large"
                    :disabled="!order.codeVerified"
                    :loading="acting"
                    @click="doComplete"
                  >
                    确认收到物品并完成交换
                  </el-button>
                  <el-button v-if="!order.codeVerified" plain @click="doCancel">取消交换</el-button>
                  <el-button text type="danger" @click="disputeDialog = true">申请纠纷仲裁</el-button>
                </div>
              </div>

              <!-- 发起方视角：输入核销码验证 -->
              <div v-else-if="detail.myRole === 'INITIATOR'" class="verify-box">
                <template v-if="!order.codeVerified">
                  <p class="guide-text">线下当面查验物品无误后，请向对方获取 6 位核销码并在此输入核验：</p>
                  <div class="verify-input-row">
                    <el-input v-model="verifyCodeInput" size="large" maxlength="6" placeholder="请输入 6 位核销码" />
                    <el-button type="primary" size="large" :loading="acting" @click="doVerifyCode">验证核销码</el-button>
                  </div>
                  <div class="btn-row" style="margin-top: 12px">
                    <el-button plain @click="doCancel">取消交换</el-button>
                    <el-button text type="danger" @click="disputeDialog = true">申请纠纷仲裁</el-button>
                  </div>
                </template>
                <el-result
                  v-else
                  icon="success"
                  title="核销码校验已通过"
                  sub-title="请提醒对方在手机/电脑端点击「确认交换完成」，系统将自动完结订单并开启互评。"
                />
              </div>
            </template>

            <!-- 5. COMPLETED -->
            <template v-else-if="order.status === 'COMPLETED'">
              <el-alert
                type="success"
                show-icon
                :closable="false"
                :title="order.creditSettled ? '本次交换已完成，双向互评信用分已结算入账！' : '本次交换已完成，请双方完成互评以结算信用分！'"
              />
            </template>
          </div>

          <!-- 双向互评面板（COMPLETED 时显示） -->
          <div v-if="order.status === 'COMPLETED'" class="cb-card review-panel">
            <h3>双向互评与信用分结算（UC-05）</h3>

            <div v-if="!order.myReviewed && detail.myRole !== 'ADMIN'" class="review-form-box">
              <el-form label-position="top">
                <el-row :gutter="16">
                  <el-col :span="12">
                    <el-form-item label="对方履约综合评分" required>
                      <el-rate v-model="reviewForm.rating" show-text :texts="['极差', '较差', '一般', '良好', '非常满意']" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="实物与描述成色相符度" required>
                      <el-rate v-model="reviewForm.conditionMatch" show-text :texts="['严重不符', '差距较大', '基本相符', '较为相符', '完全一致']" />
                    </el-form-item>
                  </el-col>
                </el-row>
                <el-form-item label="评价内容">
                  <el-input
                    v-model="reviewForm.comment"
                    type="textarea"
                    :rows="3"
                    maxlength="500"
                    placeholder="分享一下本次交换体验吧（双方完成互评后自动结算信用分并写入流水）"
                  />
                </el-form-item>
                <el-button type="primary" :loading="reviewSubmitting" @click="doSubmitReview">提交评价</el-button>
              </el-form>
            </div>

            <div v-if="detail.reviews.length > 0" class="submitted-reviews">
              <div v-for="r in detail.reviews" :key="r.id" class="rev-item">
                <div class="rev-head">
                  <strong>{{ r.reviewerNickname }} → {{ r.revieweeNickname }}</strong>
                  <el-tag v-if="r.autoGenerated" size="small" type="info">超时系统默认中评</el-tag>
                  <span class="cb-muted">{{ r.createdAt }}</span>
                </div>
                <div class="rev-rates">
                  <span>综合：{{ r.rating }} 星</span>
                  <span>成色相符：{{ r.conditionMatch }} 星</span>
                </div>
                <p class="rev-text">{{ r.comment }}</p>
              </div>
            </div>
            <p v-else class="cb-muted">暂无评价记录，期待双方的真实反馈。</p>
          </div>
        </div>

        <!-- 右侧：协商留言与状态时间线 -->
        <div class="cb-card chat-panel">
          <h3>协商留言与进度日志</h3>
          <div class="msg-scroll">
            <div
              v-for="m in detail.messages"
              :key="m.id"
              class="msg-row"
              :class="{
                system: m.msgType === 'SYSTEM',
                mine: m.msgType !== 'SYSTEM' && m.senderId === auth.user?.id
              }"
            >
              <template v-if="m.msgType === 'SYSTEM'">
                <div class="sys-bubble">
                  <span>{{ m.content }}</span>
                  <small>{{ m.createdAt }}</small>
                </div>
              </template>
              <template v-else>
                <el-avatar :size="32" :src="m.senderAvatar || undefined">
                  {{ m.senderNickname.slice(0, 1) }}
                </el-avatar>
                <div class="msg-body">
                  <div class="msg-meta">{{ m.senderNickname }} · {{ m.createdAt }}</div>
                  <div class="msg-bubble">{{ m.content }}</div>
                </div>
              </template>
            </div>
          </div>

          <div v-if="isActiveOrder && detail.myRole !== 'ADMIN'" class="chat-input-bar">
            <el-input
              v-model="chatText"
              placeholder="输入协商留言（如沟通物品细节、见面地点时间）..."
              @keyup.enter="doSendMessage"
            />
            <el-button type="primary" :loading="sendingMsg" @click="doSendMessage">发送</el-button>
          </div>
        </div>
      </section>
    </template>

    <!-- 纠纷仲裁申请弹窗 -->
    <el-dialog v-model="disputeDialog" title="申请平台纠纷仲裁" width="460px">
      <p class="cb-muted" style="margin-top: 0">
        若交换过程中出现实物严重不符、恶意爽约或沟通无法解决的争议，提交后管理员将核查聊天记录与双方凭证进行仲裁处理。
      </p>
      <el-input v-model="disputeReason" type="textarea" :rows="4" placeholder="请详细描述争议经过与诉求..." />
      <template #footer>
        <el-button @click="disputeDialog = false">取消</el-button>
        <el-button type="danger" :loading="acting" @click="doRaiseDispute">提交仲裁申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { exchangeApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import type { ExchangeDetail, ExchangeStatus } from '@/types'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const acting = ref(false)
const sendingMsg = ref(false)
const reviewSubmitting = ref(false)
const detail = ref<ExchangeDetail | null>(null)
const chatText = ref('')
const verifyCodeInput = ref('')
const disputeDialog = ref(false)
const disputeReason = ref('')

const meetupForm = reactive({
  meetupTime: '',
  meetupLocation: '',
  meetupNote: ''
})

const reviewForm = reactive({
  rating: 5,
  conditionMatch: 5,
  comment: ''
})

const order = computed(() => detail.value!.order)

const isClosedAbnormal = computed(() =>
  ['REJECTED', 'CANCELLED', 'ARBITRATION_CANCELLED'].includes(order.value.status)
)

const isActiveOrder = computed(() =>
  ['PENDING', 'ACCEPTED', 'BOTH_CONFIRMED', 'AWAITING_MEETUP'].includes(order.value.status)
)

const stepIndex = computed(() => {
  const map: Record<string, number> = {
    PENDING: 0,
    ACCEPTED: 1,
    BOTH_CONFIRMED: 2,
    AWAITING_MEETUP: 3,
    COMPLETED: 5
  }
  return map[order.value.status] ?? 0
})

function statusTagType(s: ExchangeStatus) {
  if (s === 'COMPLETED') return 'success'
  if (s === 'PENDING' || s === 'ACCEPTED' || s === 'BOTH_CONFIRMED' || s === 'AWAITING_MEETUP') return 'warning'
  return 'danger'
}

async function loadDetail() {
  loading.value = true
  try {
    const res = await exchangeApi.detail(Number(route.params.id))
    detail.value = res.data
    auth.refreshUnread()
  } finally {
    loading.value = false
  }
}

async function doSendMessage() {
  if (!chatText.value.trim() || !detail.value) return
  sendingMsg.value = true
  try {
    const res = await exchangeApi.sendMessage(order.value.id, chatText.value.trim())
    detail.value.messages.push(res.data)
    chatText.value = ''
  } finally {
    sendingMsg.value = false
  }
}

async function doAccept() {
  acting.value = true
  try {
    const res = await exchangeApi.accept(order.value.id)
    detail.value = res.data
    ElMessage.success('已接受交换意向，双方物品已锁定')
  } finally {
    acting.value = false
  }
}

async function doReject() {
  const { value } = await ElMessageBox.prompt('可填写拒绝原因（选填）', '拒绝交换意向', {
    confirmButtonText: '确认拒绝',
    cancelButtonText: '取消',
    inputPlaceholder: '例如：更想换数码类物品'
  })
  acting.value = true
  try {
    const res = await exchangeApi.reject(order.value.id, value)
    detail.value = res.data
    ElMessage.success('已拒绝该交换意向')
  } finally {
    acting.value = false
  }
}

async function doCancel() {
  const { value } = await ElMessageBox.prompt('请填写取消/撤销原因', '确认取消交换', {
    confirmButtonText: '确认取消',
    cancelButtonText: '返回',
    inputPlaceholder: '例如：时间安排有变'
  })
  acting.value = true
  try {
    const res = await exchangeApi.cancel(order.value.id, value)
    detail.value = res.data
    ElMessage.success('订单已取消')
  } finally {
    acting.value = false
  }
}

async function doConfirmTerms() {
  acting.value = true
  try {
    const res = await exchangeApi.confirm(order.value.id)
    detail.value = res.data
    ElMessage.success('已确认交换条款')
  } finally {
    acting.value = false
  }
}

async function doScheduleMeetup() {
  if (!meetupForm.meetupTime || !meetupForm.meetupLocation.trim()) {
    ElMessage.warning('请完整填写约定见面时间与地点')
    return
  }
  acting.value = true
  try {
    const res = await exchangeApi.meetup(order.value.id, meetupForm)
    detail.value = res.data
    ElMessage.success('线下履约时间地点已确认，已生成 6 位核销码')
  } finally {
    acting.value = false
  }
}

async function doVerifyCode() {
  if (!verifyCodeInput.value.trim()) {
    ElMessage.warning('请输入对方出示的 6 位核销码')
    return
  }
  acting.value = true
  try {
    const res = await exchangeApi.verifyCode(order.value.id, verifyCodeInput.value.trim())
    detail.value = res.data
    ElMessage.success('核销码验证通过！')
  } finally {
    acting.value = false
  }
}

async function doComplete() {
  acting.value = true
  try {
    const res = await exchangeApi.complete(order.value.id)
    detail.value = res.data
    ElMessage.success('交换圆满完成！双方物品已置为「已交换」，快去互评吧')
    auth.refreshProfile()
  } finally {
    acting.value = false
  }
}

async function doRaiseDispute() {
  if (!disputeReason.value.trim()) {
    ElMessage.warning('请填写争议原因')
    return
  }
  acting.value = true
  try {
    const res = await exchangeApi.dispute(order.value.id, disputeReason.value.trim())
    detail.value = res.data
    disputeDialog.value = false
    disputeReason.value = ''
    ElMessage.success('纠纷仲裁申请已提交，等待管理员处理')
  } finally {
    acting.value = false
  }
}

async function doSubmitReview() {
  reviewSubmitting.value = true
  try {
    await exchangeApi.submitReview(order.value.id, reviewForm)
    ElMessage.success('评价提交成功！')
    await loadDetail()
    auth.refreshProfile()
  } finally {
    reviewSubmitting.value = false
  }
}

onMounted(loadDetail)
</script>

<style scoped>
.exchange-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-card {
  padding: 20px 24px;
}

.order-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.order-no {
  font-size: 16px;
  font-weight: 700;
}

.items-compare {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  gap: 14px;
  align-items: center;
}

@media (max-width: 820px) {
  .items-compare {
    grid-template-columns: 1fr;
  }
  .swap-icon-box {
    display: none;
  }
}

.side-card {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.side-badge {
  font-size: 12px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 6px;
  align-self: flex-start;
}

.side-badge.initiator {
  background: #e0f2fe;
  color: #0369a1;
}

.side-badge.recipient {
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
}

.side-item {
  display: flex;
  gap: 12px;
  cursor: pointer;
}

.side-item img {
  width: 88px;
  height: 68px;
  object-fit: cover;
  border-radius: 8px;
}

.it-name {
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 4px;
}

.side-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 10px;
  border-top: 1px solid #f1f5f9;
}

.contact-txt {
  font-size: 13px;
  font-weight: 600;
  color: var(--cb-primary);
}

.swap-icon-box {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #fff;
  border: 1px solid var(--cb-border);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: var(--cb-shadow);
}

.work-grid {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  gap: 18px;
  align-items: start;
}

@media (max-width: 900px) {
  .work-grid {
    grid-template-columns: 1fr;
  }
}

.left-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.action-panel,
.review-panel,
.chat-panel {
  padding: 20px 22px;
}

.action-panel h3,
.review-panel h3,
.chat-panel h3 {
  margin: 0 0 14px;
  font-size: 16px;
}

.guide-text {
  margin: 0 0 14px;
  font-size: 14px;
  line-height: 1.65;
  color: var(--cb-text-secondary);
}

.confirm-status {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.btn-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.meetup-info-box {
  background: #f8fafc;
  border: 1px solid var(--cb-border);
  border-radius: 10px;
  padding: 12px 14px;
  margin-bottom: 14px;
  font-size: 14px;
  line-height: 1.8;
}

.code-panel {
  text-align: center;
  background: linear-gradient(135deg, #f0fdfa, #ecfdf5);
  border: 1.5px dashed #0f766e;
  border-radius: 12px;
  padding: 18px;
}

.code-label {
  font-size: 13px;
  color: var(--cb-primary);
  font-weight: 600;
}

.code-digits {
  font-size: 36px;
  font-weight: 800;
  letter-spacing: 10px;
  color: #0f172a;
  margin: 10px 0;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
}

.verify-input-row {
  display: flex;
  gap: 10px;
}

.review-form-box {
  padding-bottom: 16px;
  margin-bottom: 16px;
  border-bottom: 1px solid #f1f5f9;
}

.submitted-reviews {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rev-item {
  padding: 12px 14px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid var(--cb-border);
}

.rev-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 6px;
}

.rev-rates {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: #b45309;
  font-weight: 600;
}

.rev-text {
  margin: 6px 0 0;
  font-size: 13px;
}

.chat-panel {
  display: flex;
  flex-direction: column;
  height: 540px;
}

.msg-scroll {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-right: 4px;
}

.msg-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.msg-row.mine {
  flex-direction: row-reverse;
}

.msg-row.system {
  justify-content: center;
}

.sys-bubble {
  background: #f1f5f9;
  color: #475569;
  padding: 6px 12px;
  border-radius: 10px;
  font-size: 12px;
  text-align: center;
  max-width: 90%;
}

.sys-bubble small {
  display: block;
  margin-top: 2px;
  color: #94a3b8;
  font-size: 11px;
}

.msg-body {
  max-width: 78%;
}

.msg-meta {
  font-size: 11px;
  color: var(--cb-text-muted);
  margin-bottom: 4px;
}

.msg-row.mine .msg-meta {
  text-align: right;
}

.msg-bubble {
  background: #f1f5f9;
  color: var(--cb-text);
  padding: 9px 13px;
  border-radius: 12px;
  font-size: 13px;
  line-height: 1.55;
  word-break: break-word;
}

.msg-row.mine .msg-bubble {
  background: var(--cb-primary);
  color: #fff;
}

.chat-input-bar {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #f1f5f9;
  display: flex;
  gap: 8px;
}
</style>
