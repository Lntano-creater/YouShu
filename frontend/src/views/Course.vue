<script setup>
// 课程表页面 — Phase 1.3 实现
</script>

<template>
  <div class="course-page">
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-semibold">📅 课程表</h2>
      <el-button type="primary">添加课程</el-button>
    </div>

    <el-card>
      <div class="empty-state">
        <el-empty description="还没有课程，点击右上角添加第一门课" />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.empty-state {
  padding: 60px 0;
}
</style>
