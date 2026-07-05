<script setup>
import { useRouter, useRoute } from 'vue-router'
import { computed } from 'vue'

const router = useRouter()
const route = useRoute()

const menuItems = [
  { path: '/dashboard', title: '首页', icon: 'DataAnalysis' },
  { path: '/course', title: '课程表', icon: 'Calendar' },
  { path: '/plan', title: '计划看板', icon: 'List' },
  { path: '/bill', title: '记账', icon: 'Money' },
  { path: '/settings', title: '设置', icon: 'Setting' },
]

const activePath = computed(() => route.path)

function navigate(path) {
  router.push(path)
}
</script>

<template>
  <div class="sidebar">
    <div class="sidebar-header">
      <h1 class="text-xl font-bold text-primary-500">有数</h1>
      <span class="text-xs text-gray-400">YouShu</span>
    </div>

    <nav class="sidebar-nav">
      <div
        v-for="item in menuItems"
        :key="item.path"
        class="nav-item"
        :class="{ active: activePath === item.path }"
        @click="navigate(item.path)"
      >
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.title }}</span>
      </div>
    </nav>

    <div class="sidebar-footer">
      <div class="text-sm text-gray-500">© 2026 YouShu</div>
    </div>
  </div>
</template>

<style scoped>
.sidebar {
  width: 200px;
  height: 100vh;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  position: fixed;
  left: 0;
  top: 0;
  z-index: 100;
}

.sidebar-header {
  padding: 20px;
  text-align: center;
  border-bottom: 1px solid #f0f0f0;
}

.sidebar-nav {
  flex: 1;
  padding: 12px 0;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 24px;
  margin: 2px 8px;
  border-radius: 8px;
  cursor: pointer;
  color: #606266;
  font-size: 14px;
  transition: all 0.2s;
}

.nav-item:hover {
  background: #f0f5ff;
  color: var(--color-primary);
}

.nav-item.active {
  background: #e8f0fe;
  color: var(--color-primary);
  font-weight: 500;
}

.sidebar-footer {
  padding: 16px 20px;
  border-top: 1px solid #f0f0f0;
  text-align: center;
}
</style>
