<template>
  <div class="dsh-app">
    <AppHeader />
    <main class="dsh-main">
      <router-view />
    </main>
    <footer class="dsh-footer">
      AI 剧本杀智能设计系统 · DeepSeek 大模型驱动 · 小模型逻辑检测与难度评分
    </footer>
  </div>
</template>

<script setup lang="ts">
import AppHeader from './components/AppHeader.vue'
</script>

<style scoped>
.dsh-app {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.dsh-main {
  flex: 1;
  max-width: 1200px;
  width: 100%;
  margin: 0 auto;
  padding: 24px 32px;
}

.dsh-footer {
  text-align: center;
  padding: 32px 16px;
  color: var(--dsw-alias-state-idle-primary);
  font-size: 0.8rem;
}
</style>