<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import {
  adminItemDetailApi,
  adminOffShelfItemApi,
  auditItemApi,
  pageAllItemsApi,
} from '@/api/item'
import { listAllCategoriesApi } from '@/api/category'
import type { Category, ItemDetailVO, ItemQuery, ItemVO } from '@/types/item'
import { conditionText, formatCurrency, formatDateTime } from '@/utils/format'
import { confirmAction, promptAction } from '@/utils/dialog'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'

const loading = ref(false)
const list = ref<ItemVO[]>([])
const total = ref(0)
const categories = ref<Category[]>([])
const detailVisible = ref(false)
const detail = ref<ItemDetailVO | null>(null)

const query = reactive<ItemQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  categoryId: '',
  status: '',
  sort: 'latest',
})

async function load() {
  loading.value = true
  try {
    const [result, categoryList] = await Promise.all([
      pageAllItemsApi({ ...query }),
      categories.value.length ? Promise.resolve(categories.value) : listAllCategoriesApi(),
    ])
    list.value = result.records
    total.value = result.total
    categories.value = categoryList
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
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
  load()
}

async function openDetail(row: ItemVO) {
  detailVisible.value = true
  detail.value = null
  try {
    detail.value = await adminItemDetailApi(row.id)
  } catch {
    detailVisible.value = false
  }
}

async function approve(row: ItemVO) {
  const confirmed = await confirmAction(`确认通过「${row.title}」的审核并上架吗？`, '审核通过', {
    confirmButtonText: '通过',
    type: 'success',
  })
  if (!confirmed) {
    return
  }
  await auditItemApi({ id: row.id, approved: true, auditRemark: '审核通过' })
  ElMessage.success('已通过审核，物品已上架')
  detailVisible.value = false
  await load()
}

async function reject(row: ItemVO) {
  const reason = await promptAction('请填写驳回理由，发布人会看到该说明', '驳回物品', '例如：图片与描述不符')
  if (!reason) {
    return
  }
  await auditItemApi({ id: row.id, approved: false, auditRemark: reason })
  ElMessage.success('已驳回，理由会通知发布人')
  detailVisible.value = false
  await load()
}

async function offShelf(row: ItemVO) {
  const confirmed = await confirmAction(
    `确认下架「${row.title}」吗？下架后物品不再出现在用户端。`,
    '下架物品',
    { confirmButtonText: '下架' },
  )
  if (!confirmed) {
    return
  }
  await adminOffShelfItemApi(row.id)
  ElMessage.success('物品已下架')
  detailVisible.value = false
  await load()
}

onMounted(load)
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="ADMIN · ITEMS"
      title="所有物品"
      subtitle="查看平台全部物品，按名称或物主搜索，并直接处理审核与下架。"
    >
      <el-tag type="success" effect="light" round>共 {{ total }} 件</el-tag>
    </PageHeader>

    <section class="filter-bar gl-card">
      <el-input
        v-model="query.keyword"
        placeholder="物品名称 / 物主姓名"
        clearable
        style="width: 230px"
        :prefix-icon="Search"
        @keyup.enter="search"
      />
      <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 150px">
        <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="待审核" :value="0" />
        <el-option label="可借" :value="1" />
        <el-option label="借出中" :value="2" />
        <el-option label="已下架" :value="3" />
        <el-option label="已驳回" :value="4" />
      </el-select>
      <el-select v-model="query.sort" style="width: 130px">
        <el-option label="最新发布" value="latest" />
        <el-option label="最热借用" value="popular" />
      </el-select>
      <el-button type="primary" @click="search">搜索</el-button>
      <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
    </section>

    <div v-loading="loading" class="item-list">
      <article v-for="item in list" :key="item.id" class="item-row gl-card">
        <div class="item-cover">
          <img v-if="item.coverImage" :src="item.coverImage" :alt="item.title" />
          <el-icon v-else :size="26"><Picture /></el-icon>
        </div>

        <div class="item-main">
          <div class="item-head">
            <h3>{{ item.title }}</h3>
            <StatusTag kind="item" :value="item.status" />
          </div>
          <div class="item-meta">
            <span>物主 {{ item.ownerName }}</span>
            <span>{{ item.categoryName }}</span>
            <span>{{ conditionText(item.conditionLevel) }}</span>
            <span>押金 {{ formatCurrency(item.deposit) }}</span>
            <span>价值 {{ formatCurrency(item.itemValue) }}</span>
            <span>借出 {{ item.borrowCount }} 次</span>
          </div>
          <p class="item-time">发布于 {{ formatDateTime(item.createTime) }}</p>
        </div>

        <div class="item-actions">
          <el-button size="small" text @click="openDetail(item)">详情</el-button>
          <template v-if="item.status === 0">
            <el-button size="small" type="success" @click="approve(item)">通过</el-button>
            <el-button size="small" type="danger" plain @click="reject(item)">驳回</el-button>
          </template>
          <el-button
            v-if="item.status === 1"
            size="small"
            type="warning"
            plain
            @click="offShelf(item)"
          >
            下架
          </el-button>
        </div>
      </article>

      <EmptyState
        v-if="!loading && !list.length"
        title="没有匹配的物品"
        description="调整搜索条件后再试。"
      />
    </div>

    <div v-if="total > (query.pageSize || 10)" class="pager">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :total="total"
        :page-size="query.pageSize"
        :current-page="query.page"
        @current-change="changePage"
      />
    </div>

    <el-drawer v-model="detailVisible" title="物品详情" size="500px">
      <div v-if="detail" class="item-detail">
        <div class="detail-cover">
          <img v-if="detail.coverImage" :src="detail.coverImage" :alt="detail.title" />
          <el-icon v-else :size="34"><Picture /></el-icon>
        </div>
        <div class="detail-head">
          <h3>{{ detail.title }}</h3>
          <StatusTag kind="item" :value="detail.status" />
        </div>
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="物主">{{ detail.ownerName }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ detail.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="成色">{{ conditionText(detail.conditionLevel) }}</el-descriptions-item>
          <el-descriptions-item label="押金">{{ formatCurrency(detail.deposit) }}</el-descriptions-item>
          <el-descriptions-item label="物品价值">{{ formatCurrency(detail.itemValue) }}</el-descriptions-item>
          <el-descriptions-item label="取还地点">{{ detail.pickupLocation || '未设置' }}</el-descriptions-item>
          <el-descriptions-item label="累计借出">{{ detail.borrowCount }} 次</el-descriptions-item>
          <el-descriptions-item label="发布时间">{{ formatDateTime(detail.createTime) }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.auditRemark" label="审核说明">
            {{ detail.auditRemark }}
          </el-descriptions-item>
        </el-descriptions>
        <div v-if="detail.description" class="detail-block">
          <strong>物品描述</strong>
          <p>{{ detail.description }}</p>
        </div>
        <div v-if="detail.borrowNote" class="detail-block">
          <strong>可借说明</strong>
          <p>{{ detail.borrowNote }}</p>
        </div>
        <div class="drawer-actions">
          <template v-if="detail.status === 0">
            <el-button type="success" @click="approve(detail as unknown as ItemVO)">通过审核</el-button>
            <el-button type="danger" plain @click="reject(detail as unknown as ItemVO)">驳回</el-button>
          </template>
          <el-button
            v-if="detail.status === 1"
            type="warning"
            plain
            @click="offShelf(detail as unknown as ItemVO)"
          >
            下架物品
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding: 16px 18px;
  margin-bottom: 16px;
}

.item-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 160px;
}

.item-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 15px 18px;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.item-row:hover {
  transform: translateX(3px);
  box-shadow: var(--gl-shadow-md);
}

.item-cover {
  width: 94px;
  height: 76px;
  border-radius: 12px;
  overflow: hidden;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  color: var(--gl-primary-dark);
  background: var(--gl-surface-soft);
}

.item-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.item-main {
  flex: 1;
  min-width: 0;
}

.item-head {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-wrap: wrap;
}

.item-head h3 {
  font-size: 15px;
  letter-spacing: -0.01em;
}

.item-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 14px;
  margin-top: 7px;
  color: var(--gl-text-2);
  font-size: 11px;
}

.item-time {
  margin-top: 5px;
  color: var(--gl-muted);
  font-size: 10px;
}

.item-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.item-detail {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-cover {
  height: 190px;
  border-radius: 14px;
  overflow: hidden;
  display: grid;
  place-items: center;
  color: var(--gl-primary-dark);
  background: var(--gl-surface-soft);
}

.detail-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.detail-head {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-wrap: wrap;
}

.detail-head h3 {
  font-size: 18px;
}

.detail-block {
  padding: 12px 14px;
  border-radius: 12px;
  background: #f6faf8;
}

.detail-block strong {
  font-size: 12px;
}

.detail-block p {
  margin-top: 5px;
  color: var(--gl-text-2);
  font-size: 12px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.drawer-actions {
  display: flex;
  gap: 8px;
  padding-top: 4px;
}

@media (max-width: 720px) {
  .item-row {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .item-actions {
    width: 100%;
    justify-content: flex-end;
  }
}
</style>
