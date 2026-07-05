<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import http from '@/api'
import { ElMessage } from 'element-plus'
import Sidebar from './Sidebar.vue'
import SakuraBg from '@/components/common/SakuraBg.vue'
import StarryBg from '@/components/common/StarryBg.vue'

const router = useRouter()
const userStore = useUserStore()

const avatarUrl = ref('')
const uploading = ref(false)

onMounted(async () => {
  try { const r = await http.get('/user/me'); avatarUrl.value = r.data.avatar || '' } catch {}
})

const fileInput = ref(null)
function triggerUpload() { fileInput.value?.click() }
async function handleFileChange(e) {
  const f = e.target.files?.[0]
  if (!f) return
  if (!['image/jpeg','image/png','image/gif','image/webp'].includes(f.type)) return ElMessage.error('仅支持 JPG、PNG、GIF、WebP')
  if (f.size > 2*1024*1024) return ElMessage.error('图片大小不能超过 2MB')
  uploading.value = true
  try {
    const fd = new FormData(); fd.append('file', f)
    const r = await http.post('/user/avatar', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    avatarUrl.value = r.data; ElMessage.success('头像更新成功')
  } catch {} finally { uploading.value = false; e.target.value = '' }
}
function handleLogout() { userStore.logout(); router.push('/login') }
</script>

<template>
  <div class="app-layout">
    <SakuraBg />
    <Sidebar />
    <div class="main-area">
      <header class="top-bar">
        <StarryBg />
        <div class="flex-1" />
        <div class="avatar-wrap" @click="triggerUpload" title="点击更换头像">
          <div class="avatar-ring" :class="{ spin: uploading }">
            <el-avatar v-if="avatarUrl" :src="avatarUrl" :size="32" class="avatar-img" />
            <el-avatar v-else :size="32" class="avatar-ph">{{ userStore.username?.charAt(0)?.toUpperCase() || 'U' }}</el-avatar>
            <span class="avatar-cam">📷</span>
          </div>
        </div>
        <input ref="fileInput" type="file" accept="image/jpeg,image/png,image/gif,image/webp" class="hidden" @change="handleFileChange" />
        <span class="user-name">{{ userStore.username || '用户' }}</span>
        <span class="sep">·</span>
        <button class="logout" @click="handleLogout">退出</button>
      </header>
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<style scoped>
.app-layout { display: flex; min-height: 100vh; position: relative; }
.main-area {
  margin-left: 220px; flex: 1; display: flex; flex-direction: column; min-width: 0;
  position: relative; z-index: 1;
}

/* ---- top bar (jade dark) ---- */
.top-bar {
  height: 52px;
  background: linear-gradient(180deg, rgba(23,32,38,0.94) 0%, rgba(26,36,42,0.9) 100%);
  backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-bottom: 1px solid rgba(255,255,255,0.05);
  display: flex; align-items: center; padding: 0 28px;
  position: sticky; top: 0; z-index: 50;
  overflow: hidden;
}
.user-name { font-size: 0.84rem; color: rgba(210,220,217,0.82); font-weight: 500; margin-left: 10px; }
.sep { color: rgba(170,185,182,0.28); margin: 0 14px; }
.logout {
  background: none; border: none; color: rgba(170,185,182,0.42);
  font-size: 0.82rem; cursor: pointer; padding: 4px 10px; border-radius: 6px; transition: all 0.2s;
}
.logout:hover { color: var(--sakura-light); background: rgba(212,136,140,0.07); }

/* ---- avatar ---- */
.avatar-wrap { cursor: pointer; flex-shrink: 0; }
.avatar-ring {
  position: relative; border-radius: 50%; padding: 2px;
  background: linear-gradient(135deg, rgba(61,122,124,0.5), rgba(200,155,110,0.35));
  transition: all 0.3s;
}
.avatar-ring:hover { transform: scale(1.08); }
.avatar-ring.spin { animation: spin 1s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
.avatar-img { display: block; }
.avatar-ph { background: linear-gradient(135deg, var(--jade-deep), var(--copper)) !important; color: #fff !important; font-weight: 600; font-size: 13px !important; }
.avatar-cam {
  position: absolute; inset: 2px; border-radius: 50%;
  background: rgba(0,0,0,0.35); display: flex; align-items: center; justify-content: center;
  opacity: 0; transition: opacity 0.2s; font-size: 0.65rem;
}
.avatar-ring:hover .avatar-cam { opacity: 1; }
.hidden { display: none; }

/* ---- content ---- */
.content { flex: 1; padding: 28px 32px; max-width: 1400px; position: relative; z-index: 1; }

@media (max-width: 768px) { .main-area { margin-left: 0; } .content { padding: 16px; } }
</style>
