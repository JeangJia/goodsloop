<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowRight,
  Bell,
  Box,
  Checked,
  Clock,
  DataLine,
  Document,
  Grid,
  Refresh,
  Tickets,
  User,
  Warning,
} from '@element-plus/icons-vue'
import { pageAllAbnormalApi } from '@/api/abnormal'
import { pageAllBorrowsApi } from '@/api/borrow'
import { listAllCategoriesApi } from '@/api/category'
import { pageAllItemsApi } from '@/api/item'
import { statOverviewApi } from '@/api/stat'
import type { AbnormalRecord, BorrowRecord } from '@/types/borrow'
import type { Category, ItemVO } from '@/types/item'
import type { StatOverview } from '@/types/stat'
import { abnormalTypeMeta, formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'

const router = useRouter()
const loading = ref(false)
const overview = ref<StatOverview | null>(null)
const pendingItems = ref<ItemVO[]>([])
const pendingItemTotal = ref(0)
const pendingBorrows = ref<BorrowRecord[]>([])
const pendingBorrowTotal = ref(0)
const returnRequests = ref<BorrowRecord[]>([])
const returnRequestTotal = ref(0)
const pendingAbnormals = ref<AbnormalRecord[]>([])
const pendingAbnormalTotal = ref(0)
const categories = ref<Category[]>([])

const today = new Intl.DateTimeFormat('zh-CN', {
  month: 'long',
  day: 'numeric',
  weekday: 'long',
}).format(new Date())

const enabledCategories = computed(() => categories.value.filter((item) => item.status === 1).length)
const disabledCategories = computed(() => categories.value.length - enabledCategories.value)
const pendingTotal = computed(
  () => pendingItemTotal.value + pendingBorrowTotal.value
    + returnRequestTotal.value + pendingAbnormalTotal.value,
)

const quickModules = computed(() => [
  {
    path: '/audit',
    label: '物品审核',
    hint: '审核学生提交的闲置',
    count: pendingItemTotal.value,
    icon: Checked,
    tone: 'amber',
  },
  {
    path: '/records',
    label: '借用记录',
    hint: '借还与异常流水',
    count: pendingBorrowTotal.value + returnRequestTotal.value + pendingAbnormalTotal.value,
    icon: Tickets,
    tone: 'blue',
  },
  {
    path: '/statistics',
    label: '统计看板',
    hint: '流转数据洞察',
    count: 0,
    icon: DataLine,
    tone: 'slate',
  },
  {
    path: '/items',
    label: '所有物品',
    hint: '全平台物品管理',
    count: overview.value?.itemTotal ?? 0,
    icon: Box,
    tone: 'green',
  },
  {
    path: '/categories',
    label: '分类管理',
    hint: '分类与启停状态',
    count: categories.value.length,
    icon: Grid,
    tone: 'green',
  },
  {
    path: '/users',
    label: '用户管理',
    hint: '账号与状态',
    count: overview.value?.userCount ?? 0,
    icon: User,
    tone: 'rose',
  },
  {
    path: '/logs',
    label: '操作日志',
    hint: '管理员操作追溯',
    count: 0,
    icon: Document,
    tone: 'slate',
  },
])

function go(path: string) {
  router.push(path)
}

async function load() {
  loading.value = true
  try {
    const [overviewData, itemPage, borrowPage, returnPage, abnormalPage, categoryList] = await Promise.all([
      statOverviewApi(),
      pageAllItemsApi({ page: 1, pageSize: 4, status: 0, sort: 'latest' }),
      pageAllBorrowsApi({ page: 1, pageSize: 4, status: 0 }),
      pageAllBorrowsApi({ page: 1, pageSize: 4, status: 5 }),
      pageAllAbnormalApi({ page: 1, pageSize: 4, handleStatus: 0 }),
      listAllCategoriesApi(),
    ])
    overview.value = overviewData
    pendingItems.value = itemPage.records
    pendingItemTotal.value = itemPage.total
    pendingBorrows.value = borrowPage.records
    pendingBorrowTotal.value = borrowPage.total
    returnRequests.value = returnPage.records
    returnRequestTotal.value = returnPage.total
    pendingAbnormals.value = abnormalPage.records
    pendingAbnormalTotal.value = abnormalPage.total
    categories.value = categoryList
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-shell dashboard-page" v-loading="loading">
    <PageHeader
      eyebrow="ADMIN · WORKBENCH"
      title="工作台"
      subtitle="把所有待办消息集中在这里，点击卡片或列表即可进入对应模块处理。"
    >
      <span class="workbench-status">
        <el-icon><Bell /></el-icon>
        {{ pendingTotal }} 项待办
      </span>
      <span class="today">{{ today }}</span>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </PageHeader>

    <div class="stat-grid">
      <div class="stat-link" @click="go('/audit')">
        <StatCard label="待审核物品" :value="pendingItemTotal" hint="审核通过后上架" tone="amber">
          <template #icon><el-icon :size="20"><Checked /></el-icon></template>
        </StatCard>
      </div>
      <div class="stat-link" @click="go('/records?tab=borrow&status=0')">
        <StatCard label="待确认借出" :value="pendingBorrowTotal" hint="预约等待物主确认" tone="blue">
          <template #icon><el-icon :size="20"><Clock /></el-icon></template>
        </StatCard>
      </div>
      <div class="stat-link" @click="go('/records?tab=abnormal&handleStatus=0')">
        <StatCard label="待处理异常" :value="pendingAbnormalTotal" hint="损坏、丢失与逾期" tone="rose">
          <template #icon><el-icon :size="20"><Warning /></el-icon></template>
        </StatCard>
      </div>
      <div class="stat-link" @click="go('/users')">
        <StatCard
          label="注册用户"
          :value="overview?.userCount ?? 0"
          :hint="`物品总数 ${overview?.itemTotal ?? 0} 件`"
          tone="green"
        >
          <template #icon><el-icon :size="20"><User /></el-icon></template>
        </StatCard>
      </div>
    </div>

    <div class="dashboard-grid">
      <div class="main-column">
        <section class="panel gl-card">
          <div class="panel-head">
            <div>
              <h3>待审核物品</h3>
              <p>新发布的闲置需要审核后才会出现在物品广场。</p>
            </div>
            <el-button text type="primary" @click="go('/audit')">
              查看全部<el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
          <div v-if="pendingItems.length" class="message-list">
            <button
              v-for="item in pendingItems"
              :key="item.id"
              type="button"
              class="message-row"
              @click="go('/audit')"
            >
              <span class="message-icon tone-amber"><el-icon><Checked /></el-icon></span>
              <span class="message-copy">
                <strong>{{ item.title }}</strong>
                <small>{{ item.ownerName }} · {{ formatDateTime(item.createTime) }}</small>
              </span>
              <el-tag type="warning" effect="light" round size="small">待审核</el-tag>
              <el-icon class="message-arrow"><ArrowRight /></el-icon>
            </button>
          </div>
          <p v-else class="empty-line">暂无待审核物品，审核队列已清空。</p>
        </section>

        <section class="panel gl-card">
          <div class="panel-head">
            <div>
              <h3>待确认借出</h3>
              <p>借用人已提交预约，等待物主或管理员确认交接。</p>
            </div>
            <el-button text type="primary" @click="go('/records?tab=borrow&status=0')">
              查看全部<el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
          <div v-if="pendingBorrows.length" class="message-list">
            <button
              v-for="record in pendingBorrows"
              :key="record.id"
              type="button"
              class="message-row"
              @click="go('/records?tab=borrow&status=0')"
            >
              <span class="message-icon tone-blue"><el-icon><Tickets /></el-icon></span>
              <span class="message-copy">
                <strong>{{ record.itemTitle }}</strong>
                <small>
                  借用人 {{ record.borrowerName }} · 预约 {{ formatDateTime(record.startTime) }}
                </small>
              </span>
              <el-tag type="primary" effect="light" round size="small">待借出</el-tag>
              <el-icon class="message-arrow"><ArrowRight /></el-icon>
            </button>
          </div>
          <p v-else class="empty-line">暂无待确认借出记录。</p>
        </section>

        <section class="panel gl-card">
          <div class="panel-head">
            <div>
              <h3>待确认归还</h3>
              <p>借用双方已确认归还，等待管理员最终核验。</p>
            </div>
            <el-button text type="primary" @click="go('/records?tab=borrow&status=5')">
              查看全部<el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
          <div v-if="returnRequests.length" class="message-list">
            <button
              v-for="record in returnRequests"
              :key="record.id"
              type="button"
              class="message-row"
              @click="go('/records?tab=borrow&status=5')"
            >
              <span class="message-icon tone-amber"><el-icon><Clock /></el-icon></span>
              <span class="message-copy">
                <strong>{{ record.itemTitle }}</strong>
                <small>{{ record.borrowerName }} 借用 · {{ formatDateTime(record.endTime) }} 到期</small>
              </span>
              <el-tag type="primary" effect="light" round size="small">待确认归还</el-tag>
              <el-icon class="message-arrow"><ArrowRight /></el-icon>
            </button>
          </div>
          <p v-else class="empty-line">暂无待确认归还记录。</p>
        </section>

        <section class="panel gl-card">
          <div class="panel-head">
            <div>
              <h3>待处理异常</h3>
              <p>借用双方登记的损坏、丢失或其他异常需要管理员跟进。</p>
            </div>
            <el-button text type="primary" @click="go('/records?tab=abnormal&handleStatus=0')">
              查看全部<el-icon><ArrowRight /></el-icon>
            </el-button>
          </div>
          <div v-if="pendingAbnormals.length" class="message-list">
            <button
              v-for="record in pendingAbnormals"
              :key="record.id"
              type="button"
              class="message-row"
              @click="go('/records?tab=abnormal&handleStatus=0')"
            >
              <span class="message-icon tone-rose"><el-icon><Warning /></el-icon></span>
              <span class="message-copy">
                <strong>{{ record.itemTitle }}</strong>
                <small>{{ record.reporterName }} · {{ formatDateTime(record.createTime) }}</small>
              </span>
              <el-tag :type="abnormalTypeMeta(record.type).type" effect="light" round size="small">
                {{ record.typeDesc || abnormalTypeMeta(record.type).text }}
              </el-tag>
              <el-icon class="message-arrow"><ArrowRight /></el-icon>
            </button>
          </div>
          <p v-else class="empty-line">暂无待处理异常。</p>
        </section>
      </div>

      <aside class="side-column">
        <section class="panel gl-card">
          <div class="panel-head">
            <div>
              <h3>快捷入口</h3>
              <p>下面所有管理模块都在这里。</p>
            </div>
          </div>
          <div class="quick-list">
            <button
              v-for="item in quickModules"
              :key="item.path"
              type="button"
              class="quick-link"
              @click="go(item.path)"
            >
              <span class="quick-icon" :class="`tone-${item.tone}`">
                <el-icon><component :is="item.icon" /></el-icon>
              </span>
              <span class="quick-copy">
                <strong>{{ item.label }}</strong>
                <small>{{ item.hint }}</small>
              </span>
              <span v-if="item.count" class="quick-count">{{ item.count }}</span>
              <el-icon class="quick-arrow"><ArrowRight /></el-icon>
            </button>
          </div>
        </section>

        <section class="panel gl-card">
          <div class="panel-head">
            <div>
              <h3>流转概况</h3>
              <p>平台实时数据快照。</p>
            </div>
            <el-button text type="primary" @click="go('/statistics')">统计</el-button>
          </div>
          <div class="overview-grid">
            <div class="overview-item">
              <span>物品总数</span>
              <strong>{{ overview?.itemTotal ?? 0 }}</strong>
            </div>
            <div class="overview-item">
              <span>当前可借</span>
              <strong>{{ overview?.availableCount ?? 0 }}</strong>
            </div>
            <div class="overview-item">
              <span>借用中</span>
              <strong>{{ overview?.borrowingCount ?? 0 }}</strong>
            </div>
            <div class="overview-item">
              <span>异常率</span>
              <strong>{{ overview?.abnormalRate ?? 0 }}%</strong>
            </div>
          </div>
        </section>

        <section class="panel gl-card category-panel" @click="go('/categories')">
          <div class="panel-head">
            <div>
              <h3>分类概况</h3>
              <p>维护分类启停与排序。</p>
            </div>
            <el-icon class="category-arrow"><ArrowRight /></el-icon>
          </div>
          <div class="category-overview">
            <div>
              <strong>{{ categories.length }}</strong>
              <span>全部分类</span>
            </div>
            <div>
              <strong class="text-green">{{ enabledCategories }}</strong>
              <span>启用中</span>
            </div>
            <div>
              <strong class="text-muted">{{ disabledCategories }}</strong>
              <span>已停用</span>
            </div>
          </div>
        </section>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.dashboard-page {
  min-height: 100%;
}

.workbench-status {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 10px;
  border-radius: 999px;
  color: var(--gl-primary-dark);
  background: var(--gl-surface-soft);
  font-size: 12px;
  font-weight: 600;
}

.today {
  color: var(--gl-muted);
  font-size: 12px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.stat-link {
  min-width: 0;
  cursor: pointer;
  border-radius: var(--gl-radius);
}

.stat-link:focus-visible {
  outline: 2px solid var(--gl-primary);
  outline-offset: 3px;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(300px, 0.85fr);
  gap: 18px;
  align-items: start;
}

.main-column,
.side-column {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.side-column {
  position: sticky;
  top: 88px;
}

.panel {
  overflow: hidden;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  padding: 17px 20px;
  border-bottom: 1px solid var(--gl-border);
}

.panel-head h3 {
  font-size: 15px;
  letter-spacing: -0.01em;
}

.panel-head p {
  margin-top: 3px;
  color: var(--gl-muted);
  font-size: 11px;
  line-height: 1.5;
}

.panel-head :deep(.el-button) {
  margin-top: -4px;
  flex-shrink: 0;
}

.panel-head :deep(.el-button .el-icon) {
  margin-left: 3px;
}

.message-list {
  display: flex;
  flex-direction: column;
}

.message-row {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  padding: 12px 20px;
  border: none;
  border-top: 1px solid var(--gl-border);
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.2s ease;
}

.message-row:first-child {
  border-top: none;
}

.message-row:hover {
  background: var(--gl-surface-soft);
}

.message-icon {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  color: #0e9f6e;
  background: #eaf8f2;
}

.message-icon.tone-blue {
  color: #3b82f6;
  background: #edf4ff;
}

.message-icon.tone-rose {
  color: #ef4444;
  background: #fff0f0;
}

.message-copy {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.message-copy strong {
  overflow: hidden;
  color: var(--gl-text);
  font-size: 13px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.message-copy small {
  overflow: hidden;
  color: var(--gl-muted);
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.message-arrow {
  flex-shrink: 0;
  color: #b4c1bb;
  font-size: 13px;
}

.empty-line {
  padding: 24px 20px;
  color: var(--gl-muted);
  font-size: 12px;
}

.quick-list {
  padding: 7px;
}

.quick-link {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 9px 10px;
  border: none;
  border-radius: 10px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.2s ease;
}

.quick-link:hover {
  background: var(--gl-surface-soft);
}

.quick-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  color: #0e9f6e;
  background: #eaf8f2;
}

.quick-icon.tone-amber {
  color: #d97706;
  background: #fff7e8;
}

.quick-icon.tone-blue {
  color: #3b82f6;
  background: #edf4ff;
}

.quick-icon.tone-slate {
  color: #64748b;
  background: #f1f5f9;
}

.quick-icon.tone-rose {
  color: #ef4444;
  background: #fff0f0;
}

.quick-copy {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.quick-copy strong {
  color: var(--gl-text);
  font-size: 12px;
  font-weight: 600;
}

.quick-copy small {
  color: var(--gl-muted);
  font-size: 10px;
}

.quick-count {
  min-width: 22px;
  padding: 2px 6px;
  border-radius: 999px;
  color: var(--gl-primary-dark);
  background: var(--gl-surface-soft);
  font-size: 10px;
  font-weight: 700;
  text-align: center;
}

.quick-arrow {
  color: #b4c1bb;
  font-size: 12px;
}

.overview-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  background: var(--gl-border);
}

.overview-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 15px 20px;
  background: #fff;
}

.overview-item span {
  color: var(--gl-muted);
  font-size: 11px;
}

.overview-item strong {
  color: var(--gl-text);
  font-size: 20px;
  letter-spacing: -0.03em;
}

.category-panel {
  cursor: pointer;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.category-panel:hover {
  transform: translateY(-2px);
  box-shadow: var(--gl-shadow-md);
}

.category-arrow {
  color: #b4c1bb;
  font-size: 14px;
}

.category-overview {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  padding: 16px 20px 18px;
}

.category-overview div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.category-overview strong {
  color: var(--gl-text);
  font-size: 21px;
  letter-spacing: -0.03em;
}

.category-overview span {
  color: var(--gl-muted);
  font-size: 10px;
}

.text-green {
  color: var(--gl-primary) !important;
}

.text-muted {
  color: var(--gl-muted) !important;
}

@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .side-column {
    position: static;
  }
}

@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }

  .workbench-status,
  .today {
    display: none;
  }
}
</style>
