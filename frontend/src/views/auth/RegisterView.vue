<template>
  <div class="auth-page">
    <div class="auth-card cb-card">
      <div class="auth-head">
        <div class="logo">易</div>
        <h1>学生账号注册</h1>
        <p>使用学号唯一注册，初始赠送 100 诚信积分</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="学号（唯一标识）" prop="studentNo">
          <el-input v-model="form.studentNo" size="large" placeholder="例如 20260108" />
        </el-form-item>

        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" size="large" placeholder="2-30 个字符" />
        </el-form-item>

        <el-form-item label="登录密码" prop="password">
          <el-input v-model="form.password" size="large" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>

        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="所在校区">
              <el-select v-model="form.campus" size="large" style="width: 100%">
                <el-option label="东校区" value="东校区" />
                <el-option label="西校区" value="西校区" />
                <el-option label="南校区" value="南校区" />
                <el-option label="主校区" value="主校区" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="微信号 / QQ（选填）">
              <el-input v-model="form.contactInfo" size="large" placeholder="方便达成意向后联系" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-button type="primary" size="large" :loading="loading" style="width: 100%; margin-top: 6px" @click="onSubmit">
          注册并自动登录
        </el-button>
      </el-form>

      <div class="auth-foot">
        已有账号？<router-link to="/login">立即登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance } from 'element-plus'
import { authApi } from '@/api'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  studentNo: '',
  nickname: '',
  password: '',
  campus: '东校区',
  contactInfo: ''
})

const rules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { min: 4, max: 32, message: '学号长度 4-32 位', trigger: 'blur' }
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 30, message: '昵称长度 2-30 位', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 40, message: '密码长度至少 6 位', trigger: 'blur' }
  ]
}

async function onSubmit() {
  await formRef.value?.validate()
  loading.value = true
  try {
    const res = await authApi.register(form)
    auth.setSession(res.data)
    ElMessage.success('注册成功！已为您赠送初始信用分')
    router.push('/')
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
  background: radial-gradient(circle at bottom left, #ccfbf1 0%, #f8fafc 50%, #e0f2fe 100%);
}

.auth-card {
  width: 100%;
  max-width: 460px;
  padding: 34px 30px;
}

.auth-head {
  text-align: center;
  margin-bottom: 22px;
}

.logo {
  width: 50px;
  height: 50px;
  margin: 0 auto 10px;
  border-radius: 14px;
  background: linear-gradient(135deg, #0f766e, #14b8a6);
  color: #fff;
  font-size: 24px;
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

.auth-foot {
  margin-top: 18px;
  text-align: center;
  font-size: 13px;
  color: var(--cb-text-secondary);
}

.auth-foot a {
  color: var(--cb-primary);
  font-weight: 600;
}
</style>
