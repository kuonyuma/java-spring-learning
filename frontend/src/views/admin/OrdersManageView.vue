<template>
  <div class="cb-card page-card">
    <div class="toolbar">
      <el-input v-model="query.keyword" clearable placeholder="搜索订单号 / 用户名 / 物品标题" style="width: 260px" @keyup.enter="onSearch" />
      <el-select v-model="query.status" clearable placeholder="订单状态" style="width: 145px" @change="onSearch">
        <el-option label="意向中" value="PENDING" />
        <el-option label="已接受" value="ACCEPTED" />
        <el-option label="双方确认" value="BOTH_CONFIRMED" />
        <el-option label="待履约" value="AWAITING_MEETUP" />
        <el-option label="已完成" value="COMPLETED" />
        <el-option label="已拒绝" value="REJECTED" />
        <el-option label="已取消" value="CANCELLED" />
        <el-option label="仲裁取消" value="ARBITRATION_CANCELLED" />
      </el-select>
      <el-switch v-model="query.disputeOnly" active-text="仅看纠纷订单" @change="onSearch" />
      <el-button type="primary" @click="onSearch">查询</el-button>
    </div>

    <el-table :data="orders" v-loading="loading" stripe>
      <el-table-column prop="orderNo" label="交换单号" width="175" />
      <el-table-column label="交换双方与物品" min-width="290">
        <template #default="{ row }">
          <div style="font-size: 13px">
            <strong>{{ row.initiator.nickname }}</strong>《{{ row.offerItem.title }}》
            <span style="color: #0f766e; margin: 0 6px">⇄</span>
            <strong>{{ row.recipient.nickname }}</strong>《{{ row.targetItem.title }}》
          </div>
          <div v-if="row.disputeReason" style="color: #dc2626; font-size: 12px; margin-top: 3px">
            争议原因：{{ row.disputeReason }}
          </div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="130">
        <template #default="{ row }">
          <el-tag :type="row.status === 'COMPLETED' ? 'success' : row.disputeFlag ? 'danger' : 'warning'" size="small">
            {{ row.statusLabel }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="履约/核销" width="135">
        <template #default="{ row }">
          <div class="cb-muted">{{ row.meetupLocation || '未约定' }}</div>
          <div v-if="row.verifyCode" class="cb-muted">码：{{ row.verifyCode }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="165" />
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button size="small" plain @click="openDetail(row.id)">查看详情</el-button>
          <el-button
            v-if="['PENDING', 'ACCEPTED', 'BOTH_CONFIRMED', 'AWAITING_MEETUP'].includes(row.status)"
            size="small"
            type="danger"
            plain
            @click="openArbitrate(row)"
          >
            纠纷仲裁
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

    <!-- 订单详情与聊天记录抽屉 -->
    <el-drawer v-model="detailDrawer" title="交换订单全量详情" size="500px">
      <template v-if="activeDetail">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="交换单号">{{ activeDetail.order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="当前状态">{{ activeDetail.order.statusLabel }}</el-descriptions-item>
          <el-descriptions-item label="发起方">{{ activeDetail.order.initiator.nickname }}（{{ activeDetail.initiatorContact || '无' }}）</el-descriptions-item>
          <el-descriptions-item label="接收方">{{ activeDetail.order.recipient.nickname }}（{{ activeDetail.recipientContact || '无' }}）</el-descriptions-item>
          <el-descriptions-item label="履约约定">{{ activeDetail.order.meetupTime || '-' }} · {{ activeDetail.order.meetupLocation || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="activeDetail.order.disputeReason" label="争议描述">{{ activeDetail.order.disputeReason }}</el-descriptions-item>
          <el-descriptions-item v-if="activeDetail.order.arbitrationResult" label="仲裁结论">{{ activeDetail.order.arbitrationResult }}</el-descriptions-item>
        </el-descriptions>

        <h4 style="margin: 18px 0 10px">双方协商留言取证</h4>
        <div class="drawer-msgs">
          <div v-for="m in activeDetail.messages" :key="m.id" class="d-msg">
            <div class="cb-muted">{{ m.senderNickname }}（{{ m.msgType }}） · {{ m.createdAt }}</div>
            <div>{{ m.content }}</div>
          </div>
        </div>
      </template>
    </el-drawer>

    <!-- 纠纷仲裁弹窗 -->
    <el-dialog v-model="arbDialog" title="订单纠纷仲裁（强制取消与责任判定）" width="500px">
      <el-form label-position="top">
        <el-form-item label="判定责任方" required>
          <el-radio-group v-model="arbForm.liableParty">
            <el-radio value="NONE">双方无责（和平取消释放物品）</el-radio>
            <el-radio value="INITIATOR">发起方责任（{{ arbOrder?.initiator.nickname }}）</el-radio>
            <el-radio value="RECIPIENT">接收方责任（{{ arbOrder?.recipient.nickname }}）</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item v-if="arbForm.liableParty !== 'NONE'" label="对责任方扣除信用分值">
          <el-input-number v-model="arbForm.creditPenalty" :min="0" :max="100" />
        </el-form-item>

        <el-form-item v-if="arbForm.liableParty !== 'NONE'">
          <el-checkbox v-model="arbForm.forceOffShelfLiableItem">同步将责任方违规物品强制下架</el-checkbox>
        </el-form-item>

        <el-form-item label="仲裁结论说明（将通知双方并记入订单）" required>
          <el-input v-model="arbForm.arbitrationResult" type="textarea" :rows="3" placeholder="例如：经核查协商记录，发起方未如实说明物品缺陷，判定发起方负责并释放接收方物品。" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="arbDialog = false">取消</el-button>
        <el-button type="danger" @click="doArbitrate">确认仲裁并强制取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import type { ExchangeDetail, ExchangeOrder } from '@/types'

const route = useRoute()
const loading = ref(false)
const orders = ref<ExchangeOrder[]>([])
const total = ref(0)

const query = reactive({
  keyword: '',
  status: '',
  disputeOnly: route.query.disputeOnly === 'true',
  page: 1,
  size: 10
})

const detailDrawer = ref(false)
const activeDetail = ref<ExchangeDetail | null>(null)

const arbDialog = ref(false)
const arbOrder = ref<ExchangeOrder | null>(null)
const arbForm = reactive({
  liableParty: 'NONE' as 'NONE' | 'INITIATOR' | 'RECIPIENT',
  creditPenalty: 15,
  forceOffShelfLiableItem: false,
  arbitrationResult: ''
})

async function load() {
  loading.value = true
  try {
    const res = await adminApi.orders({
      keyword: query.keyword || undefined,
      status: query.status || undefined,
      disputeOnly: query.disputeOnly,
      page: query.page,
      size: query.size
    })
    orders.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  load()
}

async function openDetail(id: number) {
  const res = await adminApi.orderDetail(id)
  activeDetail.value = res.data
  detailDrawer.value = true
}

function openArbitrate(order: ExchangeOrder) {
  arbOrder.value = order
  arbForm.liableParty = 'INITIATOR'
  arbForm.creditPenalty = 15
  arbForm.forceOffShelfLiableItem = false
  arbForm.arbitrationResult = ''
  arbDialog.value = true
}

async function doArbitrate() {
  if (!arbOrder.value || !arbForm.arbitrationResult.trim()) {
    ElMessage.warning('请填写仲裁结论说明')
    return
  }
  await adminApi.arbitrateOrder(arbOrder.value.id, arbForm)
  ElMessage.success('纠纷仲裁已完成，相关物品与信用分已同步更新')
  arbDialog.value = false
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
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.drawer-msgs {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.d-msg {
  padding: 10px 12px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid var(--cb-border);
  font-size: 13px;
}
</style>
