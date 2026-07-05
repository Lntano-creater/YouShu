<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import Sidebar from './Sidebar.vue'

const router = useRouter()
const userStore = useUserStore()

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
          <span class="text-sm text-gray-600">👤 {{ userStore.username || '用户' }}</span>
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
</style>
