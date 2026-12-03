<script setup lang="ts">
withDefaults(
  defineProps<{
    title?: string
    description?: string
  }>(),
  { title: '这里还空着', description: '换个筛选条件，或者成为第一个分享的人。' },
)
</script>

<template>
  <div class="empty">
    <div class="orb">
      <el-icon :size="30"><Box /></el-icon>
    </div>
    <h4>{{ title }}</h4>
    <p>{{ description }}</p>
    <slot />
  </div>
</template>

<style scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 56px 20px;
  text-align: center;
  background: rgba(255, 255, 255, 0.7);
  border: 1px dashed rgba(16, 35, 28, 0.14);
  border-radius: var(--gl-radius);
}

.orb {
  width: 64px;
  height: 64px;
  display: grid;
  place-items: center;
  border-radius: 22px;
  color: var(--gl-primary-dark);
  background: var(--gl-surface-soft);
  margin-bottom: 4px;
}

h4 {
  font-size: 16px;
  font-weight: 700;
}

p {
  color: var(--gl-text-2);
  font-size: 13px;
  max-width: 360px;
}
</style>
