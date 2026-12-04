<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { View } from '@element-plus/icons-vue'
import { adminItemDetailApi, auditItemApi, pageAllItemsApi } from '@/api/item'
import { listAllCategoriesApi } from '@/api/category'
import type { Category, ItemDetailVO, ItemQuery, ItemVO } from '@/types/item'
import { conditionText, formatCurrency, formatDateTime } from '@/utils/format'
import { confirmAction } from '@/utils/dialog'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'

const loading = ref(false)
const list = ref<ItemVO[]>([])
const total = ref(0)
const categories = ref<Category[]>([])
const drawerVisible = ref(false)
const detail = ref<ItemDetailVO | null>(null)

const rejectVisible = ref(false)
const rejectRemark = ref('')
const rejectTarget = ref<ItemVO | null>(null)

const query = reactive<ItemQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  categoryId: '',
  status: 0,
  sort: 'latest',
})

async function load() {
  loading.value = true
  try {
    const result = await pageAllItemsApi({ ...query })
    list.value = result.records
    total.value = result.total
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
  query.status = 0
  search()
}

function changePage(page: number) {
  query.page = page
  load()
}

async function openDetail(row: ItemVO) {
  drawerVisible.value = true
  detail.value = null
  try {
    detail.value = await adminItemDetailApi(row.id)
  } catch {
    drawerVisible.value = false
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
  drawerVisible.value = false
  await load()
}

function openReject(row: ItemVO) {
  rejectTarget.value = row
  rejectRemark.value = ''
  rejectVisible.value = true
}

async function submitReject() {
  if (!rejectRemark.value.trim()) {
    ElMessage.warning('请填写驳回理由')
    return
  }
  if (!rejectTarget.value) {
    return
  }
  await auditItemApi({
    id: rejectTarget.value.id,
    approved: false,
    auditRemark: rejectRemark.value.trim(),
  })
  ElMessage.success('已驳回，理由将展示给发布人')
  rejectVisible.value = false
  drawerVisible.value = false
  await load()
}

onMounted(async () => {
  categories.value = await listAllCategoriesApi().catch(() => [])
  await load()
})
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="ADMIN · REVIEW"
      title="物品审核"
      subtitle="审核学生提交的闲置物品，通过后即可在物品广场展示。"
    >
      <el-tag type="warning" effect="light" round>待审核 {{ total }}</el-tag>
    </PageHeader>

    <section class="filter-bar gl-card">
      <el-input
        v-model="query.keyword"
        placeholder="搜索物品名称"
        clearable
        style="width: 220px"
        @keyup.enter="search"
      />
      <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 150px">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" style="width: 140px">
        <el-option label="全部状态" value="" />
        <el-option label="待审核" :value="0" />
        <el-option label="可借" :value="1" />
        <el-option label="借出中" :value="2" />
        <el-option label="已下架" :value="3" />
        <el-option label="已驳回" :value="4" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
    </section>

    <el-table v-loading="loading" :data="list" class="table" row-key="id">
      <el-table-column label="物品" min-width="260">
        <template #default="{ row }">
          <div class="item-cell">
            <div class="thumb">
              <img v-if="row.coverImage" :src="row.coverImage" :alt="row.title" />
              <el-icon v-else><Picture /></el-icon>
            </div>
            <div class="item-copy">
              <strong>{{ row.title }}</strong>
              <span>{{ row.categoryName }} · {{ conditionText(row.conditionLevel) }}</span>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="ownerName" label="发布人" width="110" />
      <el-table-column label="押金" width="110">
        <template #default="{ row }">{{ formatCurrency(row.deposit) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }"><StatusTag kind="item" :value="row.status" /></template>
      </el-table-column>
      <el-table-column label="提交时间" width="150">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button size="small" text :icon="View" @click="openDetail(row)">查看</el-button>
          <template v-if="row.status === 0">
            <el-button size="small" type="primary" @click="approve(row)">通过</el-button>
            <el-button size="small" type="danger" plain @click="openReject(row)">驳回</el-button>
          </template>
        </template>
      </el-table-column>
      <template #empty>
        <EmptyState title="暂无待处理的物品" description="所有提交都已处理完毕，保持得不错。" />
      </template>
    </el-table>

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

    <el-drawer v-model="drawerVisible" title="物品详情" size="480px">
      <div v-if="detail" class="drawer-body">
        <div class="drawer-cover">
          <img v-if="detail.coverImage" :src="detail.coverImage" :alt="detail.title" />
          <el-icon v-else :size="32"><Picture /></el-icon>
        </div>
        <div class="drawer-head">
          <h3>{{ detail.title }}</h3>
          <StatusTag kind="item" :value="detail.status" />
        </div>
        <p class="drawer-desc">{{ detail.description || '暂无描述' }}</p>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="分类">{{ detail.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="成色">{{ conditionText(detail.conditionLevel) }}</el-descriptions-item>
          <el-descriptions-item label="押金">{{ formatCurrency(detail.deposit) }}</el-descriptions-item>
          <el-descriptions-item label="价值">{{ formatCurrency(detail.itemValue) }}</el-descriptions-item>
          <el-descriptions-item label="发布人">{{ detail.ownerName }}</el-descriptions-item>
          <el-descriptions-item label="联系方式">{{ detail.ownerPhone || '未填写' }}</el-descriptions-item>
        </el-descriptions>
        <div v-if="detail.borrowNote" class="drawer-note">
          <strong>可借说明</strong>
          <p>{{ detail.borrowNote }}</p>
        </div>
        <div v-if="detail.auditRemark" class="drawer-note">
          <strong>审核意见</strong>
          <p>{{ detail.auditRemark }}</p>
        </div>
      </div>
      <template #footer>
        <div v-if="detail && detail.status === 0" class="drawer-footer">
          <el-button @click="openReject(detail as unknown as ItemVO)">驳回</el-button>
          <el-button type="primary" @click="approve(detail as unknown as ItemVO)">通过审核</el-button>
        </div>
      </template>
    </el-drawer>

    <el-dialog v-model="rejectVisible" title="驳回物品" width="480px" align-center>
      <p class="reject-hint">请说明驳回原因，发布人可修改后重新提交审核。</p>
      <el-input
        v-model="rejectRemark"
        type="textarea"
        :rows="4"
        maxlength="255"
        show-word-limit
        placeholder="例如：图片与描述不符，请补充实拍图"
      />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>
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

.table {
  background: #fff;
  border-radius: var(--gl-radius);
  box-shadow: var(--gl-shadow-sm);
}

.item-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.thumb {
  width: 54px;
  height: 46px;
  border-radius: 10px;
  overflow: hidden;
  background: var(--gl-surface-soft);
  display: grid;
  place-items: center;
  color: var(--gl-primary-dark);
  flex-shrink: 0;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.item-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.item-copy strong {
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.item-copy span {
  color: var(--gl-muted);
  font-size: 11px;
}

.pager {
  margin-top: 20px;
}

.drawer-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.drawer-cover {
  width: 100%;
  aspect-ratio: 4 / 3;
  border-radius: 16px;
  overflow: hidden;
  background: var(--gl-surface-soft);
  display: grid;
  place-items: center;
  color: var(--gl-primary-dark);
}

.drawer-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.drawer-head h3 {
  font-size: 18px;
  letter-spacing: -0.02em;
}

.drawer-desc {
  color: var(--gl-text-2);
  font-size: 13px;
  line-height: 1.8;
}

.drawer-note {
  padding: 12px 14px;
  border-radius: 12px;
  background: #f6faf8;
  font-size: 12px;
  color: var(--gl-text-2);
}

.drawer-note strong {
  display: block;
  color: var(--gl-text);
  margin-bottom: 2px;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.reject-hint {
  color: var(--gl-text-2);
  font-size: 13px;
  margin-bottom: 12px;
}
</style>
