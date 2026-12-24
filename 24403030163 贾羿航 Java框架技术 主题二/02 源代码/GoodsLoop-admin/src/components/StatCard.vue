<script setup lang="ts">
withDefaults(
  defineProps<{
    label: string
    value: number | string
    hint?: string
    tone?: 'green' | 'amber' | 'blue' | 'slate' | 'rose'
  }>(),
  { tone: 'green', hint: '' },
)
</script>

<template>
  <div class="stat-card" :class="`tone-${tone}`">
    <div class="stat-icon">
      <slot name="icon">
        <el-icon :size="20"><TrendCharts /></el-icon>
      </slot>
    </div>
    <div class="stat-copy">
      <p class="stat-label">{{ label }}</p>
      <strong class="stat-value">{{ value }}</strong>
      <span v-if="hint" class="stat-hint">{{ hint }}</span>
    </div>
    <div class="glow"></div>
  </div>
</template>

<style scoped>
.stat-card {
  position: relative;
  display: flex;
  gap: 14px;
  padding: 20px;
  border-radius: var(--gl-radius);
  background: #fff;
  border: 1px solid var(--gl-border);
  box-shadow: var(--gl-shadow-sm);
  overflow: hidden;
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.stat-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--gl-shadow-md);
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  color: #fff;
  flex-shrink: 0;
  background: var(--gl-gradient);
  box-shadow: 0 8px 18px rgba(14, 159, 110, 0.25);
}

.tone-amber .stat-icon {
  background: linear-gradient(135deg, #f59e0b, #fbbf24);
  box-shadow: 0 8px 18px rgba(245, 158, 11, 0.25);
}
.tone-blue .stat-icon {
  background: linear-gradient(135deg, #3b82f6, #60a5fa);
  box-shadow: 0 8px 18px rgba(59, 130, 246, 0.25);
}
.tone-slate .stat-icon {
  background: linear-gradient(135deg, #64748b, #94a3b8);
  box-shadow: 0 8px 18px rgba(100, 116, 139, 0.22);
}
.tone-rose .stat-icon {
  background: linear-gradient(135deg, #ef4444, #fb7185);
  box-shadow: 0 8px 18px rgba(239, 68, 68, 0.22);
}

.stat-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.stat-label {
  color: var(--gl-text-2);
  font-size: 12px;
  letter-spacing: 0.02em;
}

.stat-value {
  font-size: 26px;
  line-height: 1.2;
  letter-spacing: -0.03em;
  color: var(--gl-text);
}

.stat-hint {
  color: var(--gl-muted);
  font-size: 11px;
}

.glow {
  position: absolute;
  right: -30px;
  top: -30px;
  width: 110px;
  height: 110px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(18, 185, 129, 0.16), transparent 70%);
}
</style>
