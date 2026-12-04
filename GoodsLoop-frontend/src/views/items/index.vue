<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { RefreshLeft, Search } from '@element-plus/icons-vue'
import { pageItemsApi } from '@/api/item'
import { listCategoriesApi } from '@/api/category'
import { statOverviewApi } from '@/api/stat'
import type { Category, ItemQuery, ItemVO } from '@/types/item'
import type { StatOverview } from '@/types/stat'
import ItemCard from '@/components/ItemCard.vue'
import EmptyState from '@/components/EmptyState.vue'

const loading = ref(false)
const categories = ref<Category[]>([])
const items = ref<ItemVO[]>([])
const total = ref(0)
const overview = ref<StatOverview | null>(null)

function floatingStyle(): Record<string, string> {
  const duration = 5.5 + Math.random() * 4
  return {
    animationDuration: `${duration.toFixed(2)}s`,
    animationDelay: `${(-Math.random() * duration).toFixed(2)}s`,
    '--float-distance': `${Math.round(6 + Math.random() * 10)}px`,
  }
}

const mainFloatStyle = floatingStyle()
const subFloatStyle = floatingStyle()

const query = reactive<ItemQuery>({
  page: 1,
  pageSize: 9,
  keyword: '',
  categoryId: '',
  status: '',
  sort: 'latest',
})

async function loadItems() {
  loading.value = true
  try {
    const result = await pageItemsApi({ ...query })
    items.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

async function loadMeta() {
  const [categoryList] = await Promise.all([
    listCategoriesApi().catch(() => [] as Category[]),
    statOverviewApi()
      .then((data) => {
        overview.value = data
      })
      .catch(() => undefined),
  ])
  categories.value = categoryList
}

function search() {
  query.page = 1
  loadItems()
}

function pickCategory(id: number) {
  query.categoryId = query.categoryId === id ? '' : id
  search()
}

function resetFilters() {
  query.keyword = ''
  query.categoryId = ''
  query.status = ''
  query.sort = 'latest'
  search()
}

function changePage(page: number) {
  query.page = page
  loadItems()
}

onMounted(() => {
  loadMeta()
  loadItems()
})
</script>

<template>
  <div class="page-shell">
    <section class="hero fade-up">
      <div class="hero-copy">
        <span class="hero-badge">
          <el-icon><Sunny /></el-icon>
          校园闲置循环计划
        </span>
        <h1>让每一件闲置，<br />找到下一位主人。</h1>
        <p>按时间段预约，物主确认借出，归还自动回到可借状态。轻量、透明、可追溯。</p>

        <div class="hero-search">
          <el-input
            v-model="query.keyword"
            size="large"
            placeholder="搜索相机、教材、球拍、乐器……"
            :prefix-icon="Search"
            clearable
            @keyup.enter="search"
          />
          <el-button type="primary" size="large" @click="search">搜索</el-button>
        </div>

        <div class="hero-stats">
          <div>
            <strong>{{ overview?.itemTotal ?? '--' }}</strong>
            <span>在册闲置</span>
          </div>
          <div>
            <strong>{{ overview?.availableCount ?? '--' }}</strong>
            <span>当前可借</span>
          </div>
          <div>
            <strong>{{ overview?.activeReservationCount ?? '--' }}</strong>
            <span>进行中的预约</span>
          </div>
        </div>
      </div>

      <div class="hero-art">
        <div class="art-ring ring-1"></div>
        <div class="art-ring ring-2"></div>
        <div class="art-card art-main" :style="mainFloatStyle">
          <el-icon :size="26"><Camera /></el-icon>
          <strong>索尼 A7M3</strong>
          <span>数码设备 · 押金 ¥300</span>
          <em>可借</em>
        </div>
        <div class="art-card art-sub" :style="subFloatStyle">
          <el-icon :size="20"><Reading /></el-icon>
          <strong>教材循环</strong>
          <span>借期自由 · 免费</span>
        </div>
        <div class="art-chip">
          <el-icon><RefreshRight /></el-icon>
          借还闭环
        </div>
      </div>
    </section>

    <section class="filters">
      <div class="category-pills">
        <button
          class="pill"
          :class="{ active: query.categoryId === '' }"
          type="button"
          @click="query.categoryId = ''; search()"
        >
          全部
        </button>
        <button
          v-for="category in categories"
          :key="category.id"
          class="pill"
          :class="{ active: query.categoryId === category.id }"
          type="button"
          @click="pickCategory(category.id)"
        >
          {{ category.name }}
        </button>
      </div>

      <div class="filter-actions">
        <el-select v-model="query.status" placeholder="全部状态" style="width: 130px" @change="search">
          <el-option label="全部状态" value="" />
          <el-option label="可借" :value="1" />
          <el-option label="借出中" :value="2" />
        </el-select>
        <el-select v-model="query.sort" style="width: 140px" @change="search">
          <el-option label="最新发布" value="latest" />
          <el-option label="最热借用" value="popular" />
        </el-select>
        <el-button text :icon="RefreshLeft" @click="resetFilters">重置</el-button>
      </div>
    </section>

    <section class="result-head">
      <div class="gl-section-title">物品广场</div>
      <span class="muted">共 {{ total }} 件物品</span>
    </section>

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
      title="没有找到匹配的闲置"
      description="试试更换关键词或分类，也可以发布你的第一件闲置物品。"
    />

    <div v-if="total > (query.pageSize || 9)" class="pager">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="query.pageSize"
        :current-page="query.page"
        @current-change="changePage"
      />
    </div>
  </div>
</template>

<style scoped>
.hero {
  position: relative;
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 30px;
  padding: 44px 46px;
  border-radius: var(--gl-radius-lg);
  overflow: hidden;
  background:
    radial-gradient(500px 300px at 100% 0%, rgba(245, 158, 11, 0.14), transparent 65%),
    linear-gradient(135deg, #eaf6f1 0%, #f8fbfa 55%, #fff7ea 100%);
  border: 1px solid rgba(14, 159, 110, 0.12);
  box-shadow: var(--gl-shadow-sm);
}

.hero::after {
  content: '';
  position: absolute;
  inset: auto -80px -120px auto;
  width: 380px;
  height: 380px;
  border-radius: 50%;
  border: 1px solid rgba(14, 159, 110, 0.16);
}

.hero-copy {
  position: relative;
  z-index: 2;
}

.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(14, 159, 110, 0.18);
  color: var(--gl-primary-dark);
  font-size: 12px;
  font-weight: 600;
}

.hero h1 {
  margin: 18px 0 14px;
  font-size: clamp(30px, 3.6vw, 46px);
  line-height: 1.18;
  letter-spacing: -0.045em;
}

.hero p {
  max-width: 480px;
  color: var(--gl-text-2);
  font-size: 14px;
  line-height: 1.9;
}

.hero-search {
  display: flex;
  gap: 10px;
  margin-top: 24px;
  max-width: 520px;
}

.hero-search :deep(.el-input__wrapper) {
  border-radius: 999px;
  padding: 4px 16px;
  box-shadow: 0 10px 24px rgba(16, 35, 28, 0.08);
}

.hero-search .el-button {
  border-radius: 999px;
  padding: 0 26px;
}

.hero-stats {
  display: flex;
  gap: 34px;
  margin-top: 26px;
}

.hero-stats div {
  display: flex;
  flex-direction: column;
}

.hero-stats strong {
  font-size: 24px;
  letter-spacing: -0.03em;
}

.hero-stats span {
  color: var(--gl-muted);
  font-size: 12px;
}

.hero-art {
  position: relative;
  min-height: 260px;
}

.art-ring {
  position: absolute;
  border-radius: 50%;
  border: 1px dashed rgba(14, 159, 110, 0.28);
}

.ring-1 {
  width: 260px;
  height: 260px;
  right: 10px;
  top: 0;
  animation: spin 26s linear infinite;
}

.ring-2 {
  width: 190px;
  height: 190px;
  right: 46px;
  top: 34px;
  border-style: solid;
  border-color: rgba(245, 158, 11, 0.18);
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.art-card {
  position: absolute;
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 16px 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.95);
  box-shadow: 0 18px 40px rgba(16, 35, 28, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.8);
  animation: float 7s ease-in-out infinite;
  will-change: transform;
}

.art-card:hover {
  animation-play-state: paused;
}

@keyframes float {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(calc(var(--float-distance, 9px) * -1));
  }
}

.art-card .el-icon {
  color: var(--gl-primary);
  margin-bottom: 6px;
}

.art-card strong {
  font-size: 14px;
}

.art-card span {
  color: var(--gl-muted);
  font-size: 11px;
}

.art-card em {
  position: absolute;
  top: 12px;
  right: 12px;
  font-style: normal;
  font-size: 10px;
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--gl-surface-soft);
  color: var(--gl-primary-dark);
}

.art-main {
  right: 40px;
  top: 34px;
  width: 210px;
}

.art-sub {
  left: 0;
  bottom: 24px;
  width: 170px;
  animation-delay: -2.5s;
}

.art-chip {
  position: absolute;
  right: 6px;
  bottom: 8px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border-radius: 999px;
  background: var(--gl-primary-dark);
  color: #fff;
  font-size: 12px;
  box-shadow: 0 12px 24px rgba(11, 122, 85, 0.3);
}

.filters {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin: 28px 0 22px;
  flex-wrap: wrap;
}

.category-pills {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.pill {
  border: 1px solid var(--gl-border);
  background: #fff;
  color: var(--gl-text-2);
  padding: 8px 16px;
  border-radius: 999px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.pill:hover {
  color: var(--gl-primary-dark);
  border-color: rgba(14, 159, 110, 0.4);
}

.pill.active {
  background: var(--gl-primary);
  border-color: var(--gl-primary);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 8px 18px rgba(14, 159, 110, 0.22);
}

.filter-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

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
  margin-top: 32px;
}

@media (max-width: 1024px) {
  .hero {
    grid-template-columns: 1fr;
    padding: 32px;
  }

  .hero-art {
    display: none;
  }

  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .hero {
    padding: 24px 20px;
  }

  .hero-stats {
    gap: 20px;
  }

  .grid {
    grid-template-columns: 1fr;
  }

  .filter-actions {
    width: 100%;
    flex-wrap: wrap;
  }
}
</style>
