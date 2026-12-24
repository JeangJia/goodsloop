<script setup lang="ts">
import NavBar from './components/NavBar.vue'
</script>

<template>
  <div class="layout">
    <NavBar />
    <main class="layout-main">
      <router-view v-slot="{ Component }">
        <transition name="page" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
    <footer class="layout-footer">
      <span>GoodsLoop</span>
      <span class="dot">·</span>
      <span>让闲置继续生长</span>
    </footer>
  </div>
</template>

<style scoped>
.layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.layout-main {
  flex: 1;
  padding-top: 28px;
}

.layout-footer {
  padding: 26px 0 34px;
  text-align: center;
  color: var(--gl-muted);
  font-size: 12px;
  letter-spacing: 0.04em;
}

.dot {
  margin: 0 6px;
}
</style>
