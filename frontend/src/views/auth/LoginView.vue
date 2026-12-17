<template>
  <div class="auth-page">
    <div class="auth-card cb-card">
      <div class="auth-head">
        <div class="logo">易</div>
        <h1>登录校园易物</h1>
        <p>校园二手物品以物换物交换平台 · 诚信互换零成本</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="onSubmit">
        <el-form-item label="学号 / 管理员账号" prop="studentNo">
          <el-input v-model="form.studentNo" size="large" placeholder="请输入学号（例如 20230001）" prefix-icon="User" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            size="large"
            type="password"
            show-password
            placeholder="请输入密码"
            prefix-icon="Lock"
            @keyup.enter="onSubmit"
          />
        </el-form-item>

        <el-button type="primary" size="large" :loading="loading" style="width: 100%; margin-top: 8px" @click="onSubmit">
          登录
        </el-button>
      </el-form>

      <div class="quick-demo">
        <div class="demo-title">演示体验账号（点击快速填充）</div>
        <div class="demo-btns">
          <el-button size="small" plain @click="fillDemo('20230001', '123456')">学生 · 林晓舟 (20230001)</el-button>
          <el-button size="small" plain @click="fillDemo('20230002', '123456')">学生 · 陈思远 (20230002)</el-button>
          <el-button size="small" type="warning" plain @click="fillDemo('admin', 'admin123')">管理员 (admin)</el-button>
        </div>
      </div>

      <div class="auth-foot">
        还没有账号？<router-link to="/register">立即使用学号注册</router-link>
        <span style="margin: 0 8px">|</span>
        <router-link to="/">返回物品广场</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance } from 'element-plus'
import { authApi } from '@/api'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({
  studentNo: '',
  password: ''
})

const rules = {
  studentNo: [{ required: true, message: '请输入学号或账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function fillDemo(studentNo: string, password: string) {
  form.studentNo = studentNo
  form.password = password
}

async function onSubmit() {
  await formRef.value?.validate()
  loading.value = true
  try {
    const res = await authApi.login(form)
    auth.setSession(res.data)
    ElMessage.success(`欢迎回来，${res.data.user.nickname}！`)
    const redirect = route.query.redirect as string | undefined
    if (redirect) {
      router.push(redirect)
    } else if (res.data.user.role === 'ADMIN') {
      router.push('/admin/dashboard')
    } else {
      router.push('/')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: radial-gradient(circle at top right, #ccfbf1 0%, #f8fafc 45%, #fef3c7 100%);
}

.auth-card {
  width: 100%;
  max-width: 440px;
  padding: 34px 30px;
}

.auth-head {
  text-align: center;
  margin-bottom: 24px;
}

.logo {
  width: 52px;
  height: 52px;
  margin: 0 auto 12px;
  border-radius: 14px;
  background: linear-gradient(135deg, #0f766e, #14b8a6);
  color: #fff;
  font-size: 26px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.auth-head h1 {
  margin: 0 0 6px;
  font-size: 22px;
}

.auth-head p {
  margin: 0;
  font-size: 13px;
  color: var(--cb-text-secondary);
}

.quick-demo {
  margin-top: 20px;
  padding: 12px;
  background: #f8fafc;
  border-radius: 10px;
  border: 1px dashed #cbd5e1;
}

.demo-title {
  font-size: 12px;
  color: var(--cb-text-muted);
  margin-bottom: 8px;
}

.demo-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.auth-foot {
  margin-top: 20px;
  text-align: center;
  font-size: 13px;
  color: var(--cb-text-secondary);
}

.auth-foot a {
  color: var(--cb-primary);
  font-weight: 600;
}
</style>
