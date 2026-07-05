<script setup>
// 记账页面 — Phase 1.5 实现
</script>

<template>
  <div class="bill-page">
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-semibold">💰 记账</h2>
      <el-button type="primary">记一笔</el-button>
    </div>

    <el-card>
      <div class="empty-state">
        <el-empty description="还没有记账记录，记第一笔 →" />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.empty-state {
  padding: 60px 0;
}
</style>
