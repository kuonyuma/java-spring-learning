<template>
  <div class="uploader-wrap">
    <div class="thumb-list">
      <div v-for="(url, idx) in modelValue" :key="url + idx" class="thumb-item">
        <img :src="url" alt="preview" />
        <button type="button" class="remove-btn" @click="removeAt(idx)" title="移除">
          <el-icon><Close /></el-icon>
        </button>
        <span v-if="idx === 0 && maxCount > 1" class="cover-flag">封面</span>
      </div>

      <label v-if="modelValue.length < maxCount" class="upload-trigger" :class="{ loading: uploading }">
        <input type="file" accept=".jpg,.jpeg,.png,.gif,.webp" :multiple="maxCount > 1" @change="onFileChange" hidden />
        <el-icon :size="24"><Plus /></el-icon>
        <span>{{ uploading ? '上传中...' : '上传图片' }}</span>
      </label>
    </div>
    <p class="hint">支持 JPG / PNG / GIF / WEBP，单张 ≤ 5MB，最多 {{ maxCount }} 张（自动校验文件魔数防伪造）</p>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fileApi } from '@/api'

const props = withDefaults(
  defineProps<{
    modelValue: string[]
    maxCount?: number
  }>(),
  { maxCount: 6 }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string[]): void
}>()

const uploading = ref(false)

async function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files || [])
  input.value = ''
  if (!files.length) return

  const remaining = props.maxCount - props.modelValue.length
  const selected = files.slice(0, remaining)
  uploading.value = true
  const next = [...props.modelValue]
  try {
    for (const file of selected) {
      if (file.size > 5 * 1024 * 1024) {
        ElMessage.warning(`文件 ${file.name} 超过 5MB 限制`)
        continue
      }
      const res = await fileApi.upload(file)
      next.push(res.data.url)
    }
    emit('update:modelValue', next)
  } finally {
    uploading.value = false
  }
}

function removeAt(idx: number) {
  const next = props.modelValue.filter((_, i) => i !== idx)
  emit('update:modelValue', next)
}
</script>

<style scoped>
.thumb-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.thumb-item,
.upload-trigger {
  width: 108px;
  height: 108px;
  border-radius: 10px;
  position: relative;
  overflow: hidden;
}

.thumb-item {
  border: 1px solid var(--cb-border);
  background: #f8fafc;
}

.thumb-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.remove-btn {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: none;
  background: rgba(15, 23, 42, 0.72);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.cover-flag {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: rgba(15, 118, 110, 0.86);
  color: #fff;
  font-size: 11px;
  text-align: center;
  padding: 2px 0;
}

.upload-trigger {
  border: 1.5px dashed #cbd5e1;
  background: #f8fafc;
  color: #64748b;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.upload-trigger:hover {
  border-color: var(--cb-primary);
  color: var(--cb-primary);
  background: var(--cb-primary-soft);
}

.hint {
  margin: 8px 0 0;
  font-size: 12px;
  color: var(--cb-text-muted);
}
</style>
