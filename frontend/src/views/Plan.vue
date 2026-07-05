<script setup>
// 计划看板页面 — Phase 1.4 实现
</script>

<template>
  <div class="plan-page">
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-semibold">📋 计划看板</h2>
      <el-button type="primary">新建计划</el-button>
    </div>

    <!-- 三列看板占位 -->
    <div class="grid grid-cols-3 gap-4">
      <el-card v-for="col in ['🔴 特别重要', '🟡 重要', '⚪ 普通']" :key="col" shadow="hover">
        <template #header>
          <span class="font-semibold">{{ col }}</span>
        </template>
        <div class="board-col-empty">
          <p class="text-gray-400 text-sm">此列暂无任务</p>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.board-col-empty {
  text-align: center;
  padding: 40px 0;
}

.grid-cols-3 {
  grid-template-columns: repeat(3, 1fr);
}
</style>
