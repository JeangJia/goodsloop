<script setup lang="ts">
import { computed, ref } from 'vue'
import type { ItemVO } from '@/types/item'
import { conditionText, formatCurrency, itemStatusMeta } from '@/utils/format'

const props = defineProps<{ item: ItemVO }>()

const imageError = ref(false)
const showImage = computed(() => Boolean(props.item.coverImage) && !imageError.value)
const statusMeta = computed(() => itemStatusMeta(props.item.status))
const gradientIndex = computed(() => (props.item.categoryId % 5) + 1)
</script>

<template>
  <router-link :to="`/items/${item.id}`" class="item-card">
    <div class="cover" :class="`gradient-${gradientIndex}`">
      <img
        v-if="showImage"
        :src="item.coverImage"
        :alt="item.title"
        loading="lazy"
        @error="imageError = true"
      />
      <div v-else class="cover-placeholder">
        <el-icon :size="34"><Picture /></el-icon>
        <span>{{ item.categoryName }}</span>
      </div>
      <span class="status-pill" :class="`is-${item.status}`">{{ statusMeta.text }}</span>
      <span class="borrow-count">
        <el-icon :size="13"><Tickets /></el-icon>
        {{ item.borrowCount }} 次借用
      </span>
    </div>

    <div class="body">
      <h3 class="title">{{ item.title }}</h3>
      <div class="chips">
        <span class="chip">{{ item.categoryName }}</span>
        <span class="chip">{{ conditionText(item.conditionLevel) }}</span>
      </div>
      <div class="footer">
        <div class="deposit">
          <small>押金</small>
          <strong>{{ formatCurrency(item.deposit) }}</strong>
        </div>
        <div class="owner">
          <el-avatar :size="22" class="owner-avatar">{{ item.ownerName?.slice(0, 1) }}</el-avatar>
          <span>{{ item.ownerName }}</span>
        </div>
      </div>
    </div>
  </router-link>
</template>

<style scoped>
.item-card {
  display: flex;
  flex-direction: column;
  background: var(--gl-surface);
  border: 1px solid var(--gl-border);
  border-radius: var(--gl-radius);
  overflow: hidden;
  box-shadow: var(--gl-shadow-sm);
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.28s ease;
}

.item-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--gl-shadow-md);
}

.cover {
  position: relative;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  display: grid;
  place-items: center;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.item-card:hover .cover img {
  transform: scale(1.06);
}

.gradient-1 {
  background: linear-gradient(135deg, #d9f2e6, #b7e8d3);
}
.gradient-2 {
  background: linear-gradient(135deg, #e8f0ff, #cddcff);
}
.gradient-3 {
  background: linear-gradient(135deg, #fff0d6, #ffe0b0);
}
.gradient-4 {
  background: linear-gradient(135deg, #f3e8ff, #e2ccff);
}
.gradient-5 {
  background: linear-gradient(135deg, #ffe4e6, #ffc9cf);
}

.cover-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  color: rgba(16, 35, 28, 0.42);
  font-size: 13px;
  letter-spacing: 0.08em;
}

.status-pill {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: rgba(16, 35, 28, 0.55);
  backdrop-filter: blur(8px);
}

.status-pill.is-1 {
  background: rgba(14, 159, 110, 0.92);
}
.status-pill.is-2 {
  background: rgba(245, 158, 11, 0.94);
}
.status-pill.is-4 {
  background: rgba(239, 68, 68, 0.9);
}

.borrow-count {
  position: absolute;
  right: 12px;
  bottom: 12px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 11px;
  color: #fff;
  background: rgba(16, 35, 28, 0.45);
  backdrop-filter: blur(8px);
}

.body {
  padding: 16px 18px 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.title {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: -0.01em;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 44px;
}

.chips {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.chip {
  padding: 2px 10px;
  border-radius: 999px;
  background: #f2f7f5;
  color: var(--gl-text-2);
  font-size: 11px;
}

.footer {
  margin-top: 2px;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}

.deposit {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.deposit small {
  color: var(--gl-muted);
  font-size: 11px;
}

.deposit strong {
  color: var(--gl-primary-dark);
  font-size: 17px;
}

.owner {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--gl-text-2);
}

.owner-avatar {
  background: var(--gl-surface-soft);
  color: var(--gl-primary-dark);
  font-size: 11px;
  font-weight: 700;
}
</style>
