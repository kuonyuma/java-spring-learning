<template>
  <el-dialog
    :model-value="modelValue"
    title="发起以物换物意向"
    width="540px"
    destroy-on-close
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div v-if="targetItem" class="target-preview">
      <img :src="targetItem.coverImage || '/uploads/demo/item-books.svg'" alt="" />
      <div>
        <div class="label">对方物品</div>
        <div class="name">{{ targetItem.title }}</div>
        <div class="sub">对方想换：{{ targetItem.desiredDesc }}</div>
      </div>
    </div>

    <div v-if="loading" style="padding: 20px 0">
      <el-skeleton :rows="3" animated />
    </div>

    <el-empty v-else-if="tradableItems.length === 0" description="您暂无可交换的在架闲置物品，请先发布一件物品">
      <el-button type="primary" @click="goPublish">立即去发布</el-button>
    </el-empty>

    <el-form v-else label-position="top">
      <el-form-item label="选择您要拿来交换的物品（仅展示在架物品）" required>
        <div class="offer-list">
          <div
            v-for="item in tradableItems"
            :key="item.id"
            class="offer-option"
            :class="{ selected: selectedOfferId === item.id }"
            @click="selectedOfferId = item.id"
          >
            <img :src="item.coverImage || '/uploads/demo/item-books.svg'" alt="" />
            <div class="offer-info">
              <div class="offer-title">{{ item.title }}</div>
              <div class="offer-meta">{{ item.categoryName }} · {{ item.conditionLabel }}</div>
            </div>
            <el-icon v-if="selectedOfferId === item.id" color="#0f766e" :size="20"><CircleCheckFilled /></el-icon>
          </div>
        </div>
      </el-form-item>

      <el-form-item label="给对方的协商留言">
        <el-input
          v-model="message"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="例如：你好，我的物品保存很新，方便明天下午在图书馆一楼当面看货交换吗？"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button
        type="primary"
        :disabled="!selectedOfferId || tradableItems.length === 0"
        :loading="submitting"
        @click="submit"
      >
        发送交换意向
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { exchangeApi, itemApi } from '@/api'
import type { ItemSummary } from '@/types'

const props = defineProps<{
  modelValue: boolean
  targetItem: { id: number; title: string; coverImage: string; desiredDesc: string } | null
  defaultOfferItemId?: number | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'created', orderId: number): void
}>()

const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const tradableItems = ref<ItemSummary[]>([])
const selectedOfferId = ref<number | null>(null)
const message = ref('')

watch(
  () => props.modelValue,
  async (open) => {
    if (!open) return
    loading.value = true
    message.value = ''
    try {
      const res = await itemApi.myTradable()
      tradableItems.value = res.data
      if (props.defaultOfferItemId && res.data.some((i) => i.id === props.defaultOfferItemId)) {
        selectedOfferId.value = props.defaultOfferItemId
      } else {
        selectedOfferId.value = res.data[0]?.id ?? null
      }
    } finally {
      loading.value = false
    }
  }
)

function goPublish() {
  emit('update:modelValue', false)
  router.push('/publish')
}

async function submit() {
  if (!props.targetItem || !selectedOfferId.value) return
  submitting.value = true
  try {
    const res = await exchangeApi.create({
      targetItemId: props.targetItem.id,
      offerItemId: selectedOfferId.value,
      message: message.value.trim() || undefined
    })
    ElMessage.success('交换意向已发出，已通知对方查看！')
    emit('update:modelValue', false)
    emit('created', res.data.order.id)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.target-preview {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: var(--cb-primary-soft);
  border-radius: 10px;
  margin-bottom: 16px;
}

.target-preview img {
  width: 68px;
  height: 52px;
  object-fit: cover;
  border-radius: 8px;
}

.target-preview .label {
  font-size: 11px;
  color: var(--cb-primary);
  font-weight: 700;
}

.target-preview .name {
  font-size: 14px;
  font-weight: 700;
  color: var(--cb-text);
}

.target-preview .sub {
  font-size: 12px;
  color: var(--cb-text-secondary);
}

.offer-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 220px;
  overflow-y: auto;
}

.offer-option {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border: 1.5px solid var(--cb-border);
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.15s;
}

.offer-option.selected {
  border-color: var(--cb-primary);
  background: var(--cb-primary-soft);
}

.offer-option img {
  width: 52px;
  height: 40px;
  object-fit: cover;
  border-radius: 6px;
}

.offer-info {
  flex: 1;
  min-width: 0;
}

.offer-title {
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.offer-meta {
  font-size: 12px;
  color: var(--cb-text-muted);
}
</style>
