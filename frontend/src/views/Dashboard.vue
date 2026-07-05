<script setup>
// Dashboard 首页 — Phase 1.6 实现
</script>

<template>
  <div class="dashboard-page">
    <h2 class="text-2xl font-semibold mb-6">📊 首页概览</h2>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- 今日课程卡片 -->
      <el-card shadow="hover" class="dashboard-card">
        <template #header>
          <div class="card-header">
            <span>📅 今日课程</span>
            <el-button text type="primary" size="small">查看全部</el-button>
          </div>
        </template>
        <div class="empty-state">
          <p class="text-gray-400">还没有课程，点击添加第一门课 →</p>
        </div>
      </el-card>

      <!-- 紧急计划卡片 -->
      <el-card shadow="hover" class="dashboard-card">
        <template #header>
          <div class="card-header">
            <span>📋 紧急计划</span>
            <el-button text type="primary" size="small">查看全部</el-button>
          </div>
        </template>
        <div class="empty-state">
          <p class="text-gray-400">暂无紧急计划</p>
        </div>
      </el-card>

      <!-- 今日消费卡片 -->
      <el-card shadow="hover" class="dashboard-card">
        <template #header>
          <div class="card-header">
            <span>💰 今日消费</span>
            <el-button text type="primary" size="small">记一笔</el-button>
          </div>
        </template>
        <div class="empty-state">
          <p class="text-4xl font-bold text-primary-500 mb-2">¥0.00</p>
          <p class="text-gray-400">今天还没有消费记录</p>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.dashboard-page {
  max-width: 1200px;
}

.dashboard-card {
  min-height: 200px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.empty-state {
  text-align: center;
  padding: 24px 0;
}
</style>
