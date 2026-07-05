<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import SakuraBg from '@/components/common/SakuraBg.vue'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref(null)
const form = ref({
  inviteCode: '',
  username: '',
  password: '',
  confirmPassword: '',
})
const loading = ref(false)

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== form.value.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  inviteCode: [{ required: true, message: '请输入邀请码', trigger: 'blur' }],
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度为 2-20 个字符', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 个字符', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' },
  ],
}

async function handleRegister() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.register({
      inviteCode: form.value.inviteCode,
      username: form.value.username,
      password: form.value.password,
    })
    ElMessage.success('注册成功，即将跳转登录')
    setTimeout(() => router.push('/login'), 1500)
  } catch { /* handled by interceptor */ }
  finally { loading.value = false }
}
</script>

<template>
  <div class="auth-page">
    <SakuraBg />

    <div class="auth-card">
      <div class="auth-brand">
        <span class="auth-icon">🌸</span>
        <h1 class="auth-title">加入有数</h1>
        <p class="auth-sub">通过邀请码创建你的账号</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large">
        <el-form-item label="邀请码" prop="inviteCode">
          <el-input v-model="form.inviteCode" placeholder="请输入邀请码" />
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="设置用户名（2-20字符）" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="设置密码（6-32字符）" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            placeholder="再次输入密码"
            show-password
            @keyup.enter="handleRegister"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="w-full" :loading="loading" @click="handleRegister">
            注 册
          </el-button>
        </el-form-item>
      </el-form>

      <p class="auth-footer">
        已有账号？<el-link type="primary" @click="router.push('/login')">去登录</el-link>
      </p>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(160deg, #ECF3F1 0%, #E2EDEA 40%, #DCE8E5 100%);
  position: relative;
}

.auth-card {
  width: 420px;
  padding: 44px 40px;
  background: var(--bg-card);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  position: relative;
  z-index: 1;
}

.auth-brand { text-align: center; margin-bottom: 32px; }
.auth-icon { font-size: 2.4rem; display: block; margin-bottom: 8px; }
.auth-title {
  font-size: 1.8rem;
  font-weight: 700;
  color: var(--text-primary);
  margin: 0 0 4px;
  letter-spacing: 0.08em;
}
.auth-sub {
  font-size: 0.82rem;
  color: var(--text-muted);
  margin: 0;
}

.auth-footer {
  text-align: center;
  margin-top: 20px;
  font-size: 0.85rem;
  color: var(--text-secondary);
}

.w-full { width: 100%; }
</style>
