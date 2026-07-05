<script setup>
// 设置页面 — Phase 3 完善
</script>

<template>
  <div class="settings-page">
    <h2 class="page-title">⚙ 设置</h2>

    <div class="settings-grid">
      <div class="settings-card">
        <div class="card-head">
          <span class="card-head-icon">👤</span>
          <span class="card-head-title">个人信息</span>
        </div>
        <p class="card-body-text">功能开发中，敬请期待…</p>
      </div>

      <div class="settings-card">
        <div class="card-head">
          <span class="card-head-icon">🔔</span>
          <span class="card-head-title">通知偏好</span>
        </div>
        <p class="card-body-text">功能开发中，敬请期待…</p>
      </div>

      <div class="settings-card">
        <div class="card-head">
          <span class="card-head-icon">🎨</span>
          <span class="card-head-title">外观设置</span>
        </div>
        <p class="card-body-text">功能开发中，敬请期待…</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.settings-page {
  min-height: calc(100vh - 140px);
  background: radial-gradient(ellipse at 50% 0%, rgba(139,160,175,0.05) 0%, transparent 55%);
  border-radius: var(--radius-lg);
  padding: 8px 0;
}

.page-title {
  font-size: 1.5rem; font-weight: 650; color: var(--text-primary); margin-bottom: 24px;
}

.settings-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 18px;
}

.settings-card {
  background: linear-gradient(170deg, rgba(255,255,255,0.78) 0%, rgba(245,247,249,0.7) 100%);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border: 1px solid rgba(0,0,0,0.05);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
  padding: 24px;
  transition: all 0.35s ease;
}
.settings-card:hover {
  box-shadow: var(--shadow-lg);
  transform: translateY(-2px);
  border-color: rgba(61,122,124,0.1);
}

.card-head {
  display: flex; align-items: center; gap: 12px; margin-bottom: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--border-subtle);
}
.card-head-icon { font-size: 1.3rem; }
.card-head-title { font-size: 1rem; font-weight: 600; color: var(--text-primary); }

.card-body-text {
  font-size: 0.9rem; color: var(--text-muted); margin: 0;
  text-align: center; padding: 20px 0;
}
</style>
