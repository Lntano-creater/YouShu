<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import http from '@/api'
import { ElMessage } from 'element-plus'
import Sidebar from './Sidebar.vue'

const router = useRouter()
const userStore = useUserStore()

const avatarUrl = ref('')
const uploading = ref(false)

// 加载用户信息获取头像
onMounted(async () => {
  try {
    const res = await http.get('/user/me')
    avatarUrl.value = res.data.avatar || ''
  } catch {
    // ignore
  }
})

// 点击头像触发文件选择
const fileInput = ref(null)
function triggerUpload() {
  fileInput.value?.click()
}

async function handleFileChange(e) {
  const file = e.target.files?.[0]
  if (!file) return

  // 前端校验
  const allowed = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
  if (!allowed.includes(file.type)) {
    ElMessage.error('仅支持 JPG、PNG、GIF、WebP 格式')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 2MB')
    return
  }

  uploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    const res = await http.post('/user/avatar', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    avatarUrl.value = res.data
    ElMessage.success('头像更新成功')
  } catch {
    // error handled by interceptor
  } finally {
    uploading.value = false
    // reset input so same file can be re-selected
    e.target.value = ''
  }
}

function handleLogout() {
  userStore.logout()
  router.push('/login')
}
</script>

<template>
  <div class="app-layout">
    <Sidebar />
    <div class="main-area">
      <header class="top-bar">
        <div class="flex-1" />
        <div class="flex items-center gap-3">
          <!-- 头像区域 -->
          <div class="avatar-wrapper" @click="triggerUpload" title="点击更换头像">
            <el-avatar
              v-if="avatarUrl"
              :src="avatarUrl"
              :size="32"
              class="avatar-img"
            />
            <el-avatar
              v-else
              :size="32"
              class="avatar-placeholder"
            >
              {{ userStore.username?.charAt(0)?.toUpperCase() || 'U' }}
            </el-avatar>
            <div class="avatar-overlay" v-if="!uploading">
              <span class="text-xs">📷</span>
            </div>
            <div class="avatar-overlay" v-else>
              <el-icon class="is-loading"><span>⟳</span></el-icon>
            </div>
          </div>
          <input
            ref="fileInput"
            type="file"
            accept="image/jpeg,image/png,image/gif,image/webp"
            class="hidden-input"
            @change="handleFileChange"
          />

          <span class="text-sm text-gray-600">{{ userStore.username || '用户' }}</span>
          <el-button text type="danger" size="small" @click="handleLogout">退出</el-button>
        </div>
      </header>
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<style scoped>
.app-layout {
  display: flex;
  min-height: 100vh;
}

.main-area {
  margin-left: 200px;
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.top-bar {
  height: 56px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  padding: 0 24px;
  position: sticky;
  top: 0;
  z-index: 50;
}

.content {
  flex: 1;
  padding: 24px;
  max-width: 1400px;
}

/* ---- avatar ---- */
.avatar-wrapper {
  position: relative;
  cursor: pointer;
  border-radius: 50%;
  transition: box-shadow 0.2s;
}

.avatar-wrapper:hover {
  box-shadow: 0 0 0 3px rgba(74, 144, 217, 0.3);
}

.avatar-img {
  display: block;
}

.avatar-placeholder {
  background: #4A90D9;
  color: #fff;
  font-weight: 600;
  font-size: 14px;
}

.avatar-overlay {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.2s;
}

.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}

.hidden-input {
  display: none;
}
</style>
