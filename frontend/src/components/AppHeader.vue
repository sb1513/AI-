<template>
  <header class="dsh-header">
    <div class="dsh-header__inner">
      <router-link to="/" class="dsh-header__brand">
        <span class="dsh-header__logo">🔍</span>
        <span class="dsh-header__title">AI剧本杀智能设计系统</span>
      </router-link>
      <nav class="dsh-header__nav">
        <router-link to="/" class="dsh-header__link" active-class="dsh-header__link--active" exact-active-class="dsh-header__link--active">
          创作工坊
        </router-link>
        <router-link to="/compare" class="dsh-header__link" active-class="dsh-header__link--active" exact-active-class="dsh-header__link--active">
          对比测试
        </router-link>
        <router-link to="/history" class="dsh-header__link" active-class="dsh-header__link--active" exact-active-class="dsh-header__link--active">
          历史剧本
        </router-link>
        <router-link to="/comparisons" class="dsh-header__link" active-class="dsh-header__link--active" exact-active-class="dsh-header__link--active">
          对比记录
        </router-link>
      </nav>
    </div>
  </header>
</template>

<script setup lang="ts">
</script>

<style scoped>
.dsh-header {
  background-color: var(--dsw-alias-bg-layer-1);
  border-bottom: 1px solid var(--dsw-alias-border-l1);
  position: sticky;
  top: 0;
  z-index: 100;
}

.dsh-header__inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 32px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.dsh-header__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--dsw-text-primary);
  font-weight: 600;
  font-size: 1.05rem;
}

.dsh-header__logo {
  font-size: 1.3rem;
}

.dsh-header__nav {
  display: flex;
  gap: 8px;
}

.dsh-header__link {
  padding: 6px 14px;
  border-radius: var(--dsw-radius-sm);
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
  transition: color 0.15s ease, background-color 0.15s ease;
}

.dsh-header__link:hover {
  color: var(--dsw-text-primary);
  background-color: var(--dsw-alias-bg-layer-2);
}

.dsh-header__link--active {
  color: var(--dsw-alias-state-business-primary);
  background-color: var(--dsw-alias-state-business-tertiary);
}
</style>