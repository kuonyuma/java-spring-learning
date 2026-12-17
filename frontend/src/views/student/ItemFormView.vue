<template>
  <div class="cb-container form-page">
    <div class="cb-card form-card">
      <div class="form-head">
        <h1>{{ isEdit ? '编辑闲置物品' : '发布校园闲置物品' }}</h1>
        <p>完整填写物品标签与「期望换取标签」，可立即激活智能双向匹配推荐引擎！</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-row :gutter="18">
          <el-col :xs="24" :md="14">
            <el-form-item label="物品标题" prop="title">
              <el-input v-model="form.title" maxlength="120" show-word-limit placeholder="例：RK84 三模无线机械键盘（茶轴 99新）" />
            </el-form-item>
          </el-col>
          <el-col :xs="12" :md="5">
            <el-form-item label="所属分类" prop="categoryId">
              <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="12" :md="5">
            <el-form-item label="物品成色" prop="conditionLevel">
              <el-select v-model="form.conditionLevel" placeholder="请选择成色" style="width: 100%">
                <el-option label="全新" value="NEW" />
                <el-option label="99新" value="LIKE_NEW" />
                <el-option label="9成新" value="GOOD" />
                <el-option label="8成新" value="FAIR" />
                <el-option label="明显使用痕迹" value="WORN" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="物品实拍图片（至少 1 张，首张为封面）" prop="images">
          <ImageUploader v-model="form.images" :max-count="6" />
        </el-form-item>

        <el-form-item label="物品详细描述（购买时间、功能状态、配件与瑕疵说明）" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            maxlength="2000"
            show-word-limit
            placeholder="请如实描述物品成色与使用情况，避免后续产生纠纷..."
          />
        </el-form-item>

        <div class="match-panel">
          <h3><el-icon><MagicStick /></el-icon> 双向标签配置（驱动智能推荐）</h3>
          <el-row :gutter="18">
            <el-col :xs="24" :md="12">
              <el-form-item label="这件物品属于什么标签（别人能搜到它）">
                <el-select v-model="form.ownTagIds" multiple filterable placeholder="选择物品属性标签" style="width: 100%">
                  <el-option v-for="t in tags" :key="t.id" :label="t.name" :value="t.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="补充自定义物品标签（选填，回车或逗号分隔）">
                <el-input v-model="customOwnInput" placeholder="例如：四六级资料,无线静音" />
              </el-form-item>
            </el-col>

            <el-col :xs="24" :md="12">
              <el-form-item label="我期望换取的标签（系统为你匹配对应闲置）">
                <el-select v-model="form.desiredTagIds" multiple filterable placeholder="选择期望换取的标签" style="width: 100%">
                  <el-option v-for="t in tags" :key="t.id" :label="t.name" :value="t.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="补充自定义期望标签（选填）">
                <el-input v-model="customDesiredInput" placeholder="例如：降噪耳机,手冲壶" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="期望换取的物品文字说明" prop="desiredDesc">
            <el-input
              v-model="form.desiredDesc"
              maxlength="255"
              show-word-limit
              placeholder="例如：期望换取 408 考研全套教材、护眼学习台灯或降噪耳机，欢迎留言协商！"
            />
          </el-form-item>
        </div>

        <div class="submit-row">
          <el-button size="large" @click="router.back()">取消</el-button>
          <el-button type="primary" size="large" :loading="submitting" @click="onSubmit">
            {{ isEdit ? '保存修改' : '立即发布物品' }}
          </el-button>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance } from 'element-plus'
import { itemApi, publicApi } from '@/api'
import ImageUploader from '@/components/ImageUploader.vue'
import type { Category, Tag } from '@/types'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => Boolean(route.params.id))
const formRef = ref<FormInstance>()
const submitting = ref(false)
const categories = ref<Category[]>([])
const tags = ref<Tag[]>([])
const customOwnInput = ref('')
const customDesiredInput = ref('')

const form = reactive({
  title: '',
  categoryId: undefined as number | undefined,
  conditionLevel: 'LIKE_NEW',
  description: '',
  desiredDesc: '',
  images: [] as string[],
  ownTagIds: [] as number[],
  desiredTagIds: [] as number[]
})

const rules = {
  title: [
    { required: true, message: '请填写物品标题', trigger: 'blur' },
    { min: 2, max: 120, message: '标题长度需在 2-120 字', trigger: 'blur' }
  ],
  categoryId: [{ required: true, message: '请选择物品分类', trigger: 'change' }],
  conditionLevel: [{ required: true, message: '请选择物品成色', trigger: 'change' }],
  description: [
    { required: true, message: '请填写物品详细描述', trigger: 'blur' },
    { min: 5, message: '描述至少 5 个字', trigger: 'blur' }
  ],
  desiredDesc: [{ required: true, message: '请填写期望换取的物品说明', trigger: 'blur' }],
  images: [
    {
      validator: (_rule: any, val: string[], cb: (err?: Error) => void) => {
        if (!val || val.length === 0) cb(new Error('请至少上传一张物品图片'))
        else cb()
      },
      trigger: 'change'
    }
  ]
}

function splitCustom(raw: string): string[] {
  return raw
    .split(/[,，\s]+/)
    .map((s) => s.trim())
    .filter(Boolean)
}

async function onSubmit() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    const payload = {
      title: form.title,
      categoryId: form.categoryId!,
      conditionLevel: form.conditionLevel,
      description: form.description,
      desiredDesc: form.desiredDesc,
      images: form.images,
      ownTagIds: form.ownTagIds,
      desiredTagIds: form.desiredTagIds,
      customOwnTags: splitCustom(customOwnInput.value),
      customDesiredTags: splitCustom(customDesiredInput.value)
    }
    const res = isEdit.value
      ? await itemApi.update(Number(route.params.id), payload)
      : await itemApi.publish(payload)
    ElMessage.success(res.message || '提交成功')
    router.push(`/items/${res.data.id}`)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const [cRes, tRes] = await Promise.all([publicApi.categories(), publicApi.tags()])
  categories.value = cRes.data
  tags.value = tRes.data

  if (isEdit.value) {
    const dRes = await itemApi.detail(Number(route.params.id))
    const d = dRes.data
    form.title = d.title
    form.categoryId = d.categoryId
    form.conditionLevel = d.conditionLevel
    form.description = d.description
    form.desiredDesc = d.desiredDesc
    form.images = [...d.images]
    form.ownTagIds = d.ownTags.map((t) => t.id)
    form.desiredTagIds = d.desiredTags.map((t) => t.id)
  }
})
</script>

<style scoped>
.form-card {
  max-width: 920px;
  margin: 0 auto;
  padding: 28px 30px;
}

.form-head {
  margin-bottom: 22px;
  padding-bottom: 14px;
  border-bottom: 1px solid #f1f5f9;
}

.form-head h1 {
  margin: 0 0 6px;
  font-size: 22px;
}

.form-head p {
  margin: 0;
  font-size: 13px;
  color: var(--cb-text-secondary);
}

.match-panel {
  background: var(--cb-primary-soft);
  border: 1px solid rgba(15, 118, 110, 0.22);
  border-radius: 12px;
  padding: 18px 20px 6px;
  margin: 12px 0 22px;
}

.match-panel h3 {
  margin: 0 0 14px;
  font-size: 15px;
  color: var(--cb-primary);
  display: flex;
  align-items: center;
  gap: 6px;
}

.submit-row {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
