<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import SakuraBg from '@/components/common/SakuraBg.vue'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref(null)
const form = ref({ username: '', password: '' })
const loading = ref(false)

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.login(form.value)
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } catch { /* handled by interceptor */ }
  finally { loading.value = false }
}
</script>

<template>
  <div class="auth-page">
    <SakuraBg />

    <div class="auth-card">
      <!-- brand -->
      <div class="auth-brand">
        <span class="auth-icon">🌸</span>
        <h1 class="auth-title">有数</h1>
        <p class="auth-sub">课有数 · 事有数 · 钱有数</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            show-password
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="w-full" :loading="loading" @click="handleLogin">
            登 录
          </el-button>
        </el-form-item>
      </el-form>

      <p class="auth-footer">
        还没有账号？<el-link type="primary" @click="router.push('/register')">通过邀请链接注册</el-link>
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
  width: 400px;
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
