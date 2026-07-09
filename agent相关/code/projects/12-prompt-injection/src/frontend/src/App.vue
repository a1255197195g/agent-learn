<template>
  <div class="app-wrapper">
    <header class="app-header">
      <div class="header-left">
        <span class="logo">Prompt Injection 攻防</span>
        <span class="subtitle">v1.0</span>
      </div>
      <div class="header-right">
        <span class="model-tag">Vue 3 + Vite</span>
      </div>
    </header>
    <main class="app-main">
      <router-view />
    </main>
  </div>
</template>

<script setup>
</script>

<style scoped>
.app-wrapper {
  min-height: 100vh;
  background: #f5f5f7;
  display: flex;
  flex-direction: column;
}
.app-header {
  height: 56px;
  background: #fff;
  border-bottom: 1px solid #e5e5e7;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.logo {
  font-size: 16px;
  font-weight: 600;
  color: #1d1d1f;
  letter-spacing: -0.3px;
}
.subtitle {
  font-size: 12px;
  color: #86868b;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.model-tag {
  font-size: 12px;
  color: #86868b;
  background: #f5f5f7;
  padding: 4px 10px;
  border-radius: 12px;
}
.app-main {
  flex: 1;
  padding: 24px;
  max-width: 1200px;
  width: 100%;
  margin: 0 auto;
  box-sizing: border-box;
}
</style>
