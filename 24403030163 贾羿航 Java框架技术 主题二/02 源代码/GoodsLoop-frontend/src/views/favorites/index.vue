<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Star } from '@element-plus/icons-vue'
import { pageFavoritesApi } from '@/api/favorite'
import type { ItemVO } from '@/types/item'
import PageHeader from '@/components/PageHeader.vue'
import ItemCard from '@/components/ItemCard.vue'
import EmptyState from '@/components/EmptyState.vue'

const PAGE_SIZE = 9

const loading = ref(false)
const items = ref<ItemVO[]>([])
const total = ref(0)
const page = ref(1)

async function load() {
  loading.value = true
  try {
    const result = await pageFavoritesApi({ page: page.value, pageSize: PAGE_SIZE })
    items.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

function changePage(next: number) {
  page.value = next
  load()
}

onMounted(load)
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="SAVED ITEMS"
      title="我的收藏"
      subtitle="把想借的物品先收好，等合适的时间再预约。"
    >
      <el-tag type="warning" effect="light" round>
        <el-icon><Star /></el-icon>
        已收藏 {{ total }} 件
      </el-tag>
    </PageHeader>

    <div v-if="loading" class="grid">
      <el-skeleton v-for="i in 6" :key="i" animated class="skeleton-card">
        <template #template>
          <el-skeleton-item variant="image" style="width: 100%; height: 180px; border-radius: 16px" />
          <div style="padding: 14px 4px">
            <el-skeleton-item variant="h3" style="width: 70%" />
            <el-skeleton-item variant="text" style="margin-top: 10px" />
          </div>
        </template>
      </el-skeleton>
    </div>

    <div v-else-if="items.length" class="grid">
      <ItemCard v-for="item in items" :key="item.id" :item="item" class="fade-up" />
    </div>

    <EmptyState
      v-else
      title="还没有收藏"
      description="在物品详情页点击收藏，这里会保存你感兴趣的闲置。"
    >
      <router-link to="/items">
        <el-button type="primary">去物品广场</el-button>
      </router-link>
    </EmptyState>

    <div v-if="total > PAGE_SIZE" class="pager">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="PAGE_SIZE"
        :current-page="page"
        @current-change="changePage"
      />
    </div>
  </div>
</template>

<style scoped>
.grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}

.skeleton-card {
  padding: 12px;
  background: #fff;
  border-radius: var(--gl-radius);
  border: 1px solid var(--gl-border);
}

.pager {
  margin-top: 30px;
}

@media (max-width: 1024px) {
  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .grid {
    grid-template-columns: 1fr;
  }
}
</style>
