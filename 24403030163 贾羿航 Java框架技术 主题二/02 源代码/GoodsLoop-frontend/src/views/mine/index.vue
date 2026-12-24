<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Calendar, Edit, Plus, RefreshRight, Delete } from '@element-plus/icons-vue'
import { confirmAction, promptAction } from '@/utils/dialog'
import {
  cancelBorrowApi,
  lendBorrowApi,
  pageMyBorrowsApi,
  pageOwnerBorrowsApi,
  rejectBorrowApi,
  returnBorrowApi,
} from '@/api/borrow'
import { pageMyAbnormalApi } from '@/api/abnormal'
import { deleteItemApi, itemDetailApi, offShelfItemApi, pageMyItemsApi } from '@/api/item'
import { getMyCreditApi, getReceivedReviewsApi, getPendingReviewsApi, submitReviewApi } from '@/api/review'
import type { AbnormalRecord, BorrowRecord } from '@/types/borrow'
import type { ItemDetailVO, ItemVO } from '@/types/item'
import type { ReviewItem, ReviewPending, UserCredit } from '@/types/review'
import { formatCurrency, formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'
import ItemForm from '@/components/ItemForm.vue'
import ItemFormDialog from '@/components/ItemFormDialog.vue'
import AbnormalDialog from '@/components/AbnormalDialog.vue'

type TabKey = 'publish' | 'borrow' | 'owner' | 'items' | 'review' | 'received' | 'abnormal'

const route = useRoute()
const router = useRouter()

const PAGE_SIZE = 8

const activeTab = ref<TabKey>('borrow')
const borrows = ref<BorrowRecord[]>([])
const ownerBorrows = ref<BorrowRecord[]>([])
const myItems = ref<ItemVO[]>([])
const abnormals = ref<AbnormalRecord[]>([])
const loading = ref(false)

const borrowPage = ref(1)
const borrowTotal = ref(0)
const ownerPage = ref(1)
const ownerTotal = ref(0)
const itemPage = ref(1)
const itemTotal = ref(0)
const abnormalPage = ref(1)
const abnormalTotal = ref(0)
const reviewPage = ref(1)
const reviewTotal = ref(0)
const reviews = ref<ReviewPending[]>([])
const receivedPage = ref(1)
const receivedTotal = ref(0)
const receivedReviews = ref<ReviewItem[]>([])
const credit = ref<UserCredit | null>(null)
const includeReturned = ref(false)

const ongoingCount = ref(0)
const pendingCount = ref(0)
const returnedCount = ref(0)
const abnormalCount = ref(0)

const editVisible = ref(false)
const editTarget = ref<ItemDetailVO | null>(null)
const abnormalVisible = ref(false)
const abnormalBorrowId = ref(0)
const abnormalTitle = ref('')
const reviewVisible = ref(false)
const reviewSubmitting = ref(false)
const reviewTarget = ref<ReviewPending | null>(null)
const reviewForm = ref({ borrowId: 0, rating: 5, content: '' })

const tabs = computed(() => [
  { key: 'publish' as const, label: '发布闲置', count: 0, action: true },
  { key: 'borrow' as const, label: '我的借用', count: borrowTotal.value, action: false },
  { key: 'owner' as const, label: '我出借的', count: ownerTotal.value, action: false },
  { key: 'items' as const, label: '我发布的', count: itemTotal.value, action: false },
  { key: 'review' as const, label: '待评价', count: reviewTotal.value, action: false },
  { key: 'received' as const, label: '收到的评价', count: receivedTotal.value, action: false },
  { key: 'abnormal' as const, label: '异常记录', count: abnormalTotal.value, action: false },
])

async function loadBorrows() {
  const result = await pageMyBorrowsApi({
    page: borrowPage.value,
    pageSize: PAGE_SIZE,
    includeReturned: includeReturned.value,
  })
  borrows.value = result.records
  borrowTotal.value = result.total
}

async function loadOwnerBorrows() {
  const result = await pageOwnerBorrowsApi({ page: ownerPage.value, pageSize: PAGE_SIZE })
  ownerBorrows.value = result.records
  ownerTotal.value = result.total
}

async function loadItems() {
  const result = await pageMyItemsApi({ page: itemPage.value, pageSize: PAGE_SIZE })
  myItems.value = result.records
  itemTotal.value = result.total
}

async function loadAbnormals() {
  const result = await pageMyAbnormalApi({ page: abnormalPage.value, pageSize: PAGE_SIZE })
  abnormals.value = result.records
  abnormalTotal.value = result.total
}

async function loadReviews() {
  const result = await getPendingReviewsApi({ page: reviewPage.value, pageSize: PAGE_SIZE })
  reviews.value = result.records
  reviewTotal.value = result.total
}

async function loadReceived() {
  const result = await getReceivedReviewsApi({ page: receivedPage.value, pageSize: PAGE_SIZE })
  receivedReviews.value = result.records
  receivedTotal.value = result.total
}

async function loadCredit() {
  credit.value = await getMyCreditApi()
}

async function loadBorrowStats() {
  const [ongoing, pending, returned, abnormal] = await Promise.all([
    pageMyBorrowsApi({ page: 1, pageSize: 1, status: 1 }),
    pageMyBorrowsApi({ page: 1, pageSize: 1, status: 0 }),
    pageMyBorrowsApi({ page: 1, pageSize: 1, status: 2 }),
    pageMyAbnormalApi({ page: 1, pageSize: 1 }),
  ])
  ongoingCount.value = ongoing.total
  pendingCount.value = pending.total
  returnedCount.value = returned.total
  abnormalCount.value = abnormal.total
}

function changeBorrowPage(page: number) {
  borrowPage.value = page
  loadBorrows()
}

function changeOwnerPage(page: number) {
  ownerPage.value = page
  loadOwnerBorrows()
}

function changeItemPage(page: number) {
  itemPage.value = page
  loadItems()
}

function changeAbnormalPage(page: number) {
  abnormalPage.value = page
  loadAbnormals()
}

function changeReviewPage(page: number) {
  reviewPage.value = page
  loadReviews()
}

function changeReceivedPage(page: number) {
  receivedPage.value = page
  loadReceived()
}

function toggleReturned(value: boolean) {
  includeReturned.value = value
  borrowPage.value = 1
  loadBorrows()
}

async function reloadAll() {
  loading.value = true
  try {
    borrowPage.value = 1
    ownerPage.value = 1
    itemPage.value = 1
    abnormalPage.value = 1
    reviewPage.value = 1
    receivedPage.value = 1
    await Promise.all([
      loadBorrows(),
      loadOwnerBorrows(),
      loadItems(),
      loadAbnormals(),
      loadReviews(),
      loadReceived(),
      loadBorrowStats(),
      loadCredit(),
    ])
  } finally {
    loading.value = false
  }
}

async function cancel(record: BorrowRecord) {
  const confirmed = await confirmAction('取消后该时段将被释放，确定取消预约吗？', '取消预约', {
    confirmButtonText: '取消预约',
  })
  if (!confirmed) {
    return
  }
  await cancelBorrowApi(record.id)
  ElMessage.success('预约已取消，时段已释放')
  await reloadAll()
}

async function lend(record: BorrowRecord) {
  const confirmed = await confirmAction('确认已将物品交付借用人？', '确认借出', {
    confirmButtonText: '确认借出',
    type: 'info',
  })
  if (!confirmed) {
    return
  }
  await lendBorrowApi(record.id)
  ElMessage.success('已确认借出，物品状态更新为借出中')
  await reloadAll()
}

async function requestReturn(record: BorrowRecord) {
  const confirmed = await confirmAction(
    '确认物品已实际归还？提交后需要管理员最终确认。',
    '确认归还',
    {
      confirmButtonText: '提交归还确认',
      type: 'info',
    },
  )
  if (!confirmed) {
    return
  }
  await returnBorrowApi(record.id)
  ElMessage.success('已提交归还确认，等待管理员最终确认')
  await reloadAll()
}

async function reject(record: BorrowRecord) {
  const reason = await promptAction('请填写驳回原因，借用人会看到该说明', '驳回预约', '例如：物品临时需要自用')
  if (!reason) {
    return
  }
  await rejectBorrowApi(record.id, reason)
  ElMessage.success('预约已驳回')
  await reloadAll()
}

function openAbnormal(record: BorrowRecord) {
  abnormalBorrowId.value = record.id
  abnormalTitle.value = record.itemTitle
  abnormalVisible.value = true
}

function openReview(item: ReviewPending) {
  reviewTarget.value = item
  reviewForm.value = { borrowId: item.borrowId, rating: 5, content: '' }
  reviewVisible.value = true
}

async function submitReview() {
  if (!reviewForm.value.rating) {
    ElMessage.warning('请选择评分')
    return
  }
  reviewSubmitting.value = true
  try {
    await submitReviewApi(reviewForm.value)
    ElMessage.success('评价已提交')
    reviewVisible.value = false
    await Promise.all([loadReviews(), loadCredit()])
  } finally {
    reviewSubmitting.value = false
  }
}

async function openEdit(item: ItemVO) {
  editTarget.value = await itemDetailApi(item.id)
  editVisible.value = true
}

async function offShelf(item: ItemVO) {
  const confirmed = await confirmAction(
    '下架后物品不再出现在广场，可编辑后重新提交审核。',
    '下架物品',
    { confirmButtonText: '下架' },
  )
  if (!confirmed) {
    return
  }
  await offShelfItemApi(item.id)
  ElMessage.success('已下架')
  await reloadAll()
}

async function removeItem(item: ItemVO) {
  const confirmed = await confirmAction('删除后不可恢复，确定删除这件物品吗？', '删除物品', {
    confirmButtonText: '删除',
  })
  if (!confirmed) {
    return
  }
  await deleteItemApi(item.id)
  ElMessage.success('物品已删除')
  await reloadAll()
}

function openCreateFromQuery() {
  if (route.query.create === '1') {
    activeTab.value = 'publish'
    router.replace({ path: '/mine' })
  }
}

async function onPublished() {
  await reloadAll()
  activeTab.value = 'items'
}

onMounted(async () => {
  await reloadAll()
  openCreateFromQuery()
})

// 已经停留在“我的共享”时再次点击发布，页面不会重新挂载，需要监听查询参数
watch(
  () => route.query.create,
  () => openCreateFromQuery(),
)
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="PERSONAL HUB"
      title="我的共享"
      subtitle="查看借用进度、处理出借请求，管理你发布的闲置物品。"
    >
      <el-button type="primary" :icon="Plus" @click="activeTab = 'publish'">发布闲置</el-button>
    </PageHeader>

    <section class="stat-row">
      <div class="mini-card">
        <span>借用中</span>
        <strong>{{ ongoingCount }}</strong>
      </div>
      <div class="mini-card amber">
        <span>待借出</span>
        <strong>{{ pendingCount }}</strong>
      </div>
      <div class="mini-card blue">
        <span>已归还</span>
        <strong>{{ returnedCount }}</strong>
      </div>
      <div class="mini-card rose">
        <span>异常记录</span>
        <strong>{{ abnormalCount }}</strong>
      </div>
      <div class="mini-card green">
        <span>信用分</span>
        <strong>{{ credit?.creditScore ?? '--' }}</strong>
      </div>
    </section>

    <div class="tabs">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        type="button"
        class="tab"
        :class="{ active: activeTab === tab.key, action: tab.action }"
        @click="activeTab = tab.key"
      >
        <el-icon v-if="tab.action" :size="14"><Plus /></el-icon>
        {{ tab.label }}
        <span v-if="!tab.action">{{ tab.count }}</span>
      </button>
    </div>

    <el-skeleton v-if="loading" animated :rows="6" class="gl-card loading-card" />

    <template v-else>
      <section v-if="activeTab === 'publish'" class="publish-panel gl-card fade-up">
        <ItemForm @saved="onPublished" @cancel="activeTab = 'borrow'" />
      </section>

      <section v-if="activeTab === 'borrow'" class="list">
        <div class="list-toolbar">
          <span>默认只展示进行中的借用</span>
          <el-switch
            :model-value="includeReturned"
            active-text="显示已归还"
            @change="(value: boolean | string | number) => toggleReturned(Boolean(value))"
          />
        </div>
        <article v-for="record in borrows" :key="record.id" class="record gl-card fade-up">
          <div class="record-cover">
            <img v-if="record.coverImage" :src="record.coverImage" :alt="record.itemTitle" />
            <el-icon v-else :size="22"><Picture /></el-icon>
          </div>
          <div class="record-main">
            <div class="record-head">
              <h4>{{ record.itemTitle }}</h4>
              <StatusTag kind="borrow" :value="record.status" />
            </div>
            <p class="record-sub">物主 {{ record.ownerName }}</p>
            <div class="range">
              <el-icon><Calendar /></el-icon>
              {{ formatDateTime(record.startTime) }} → {{ formatDateTime(record.endTime) }}
              <em v-if="record.overdue">逾期 {{ record.overdueDays }} 天</em>
            </div>
            <p v-if="record.handoverLocation" class="remark">取还地点：{{ record.handoverLocation }}</p>
            <p v-if="record.handoverCode" class="remark">交接码：{{ record.handoverCode }}</p>
            <p v-if="record.remark" class="remark">备注：{{ record.remark }}</p>
            <p v-if="record.cancelReason" class="remark danger">说明：{{ record.cancelReason }}</p>
          </div>
          <div class="record-actions">
            <el-button
              v-if="record.canCancel"
              size="small"
              @click="cancel(record)"
            >
              取消预约
            </el-button>
            <el-button
              v-if="record.canRequestReturn"
              size="small"
              type="success"
              @click="requestReturn(record)"
            >
              确认归还
            </el-button>
            <el-button
              v-if="record.canReportAbnormal"
              size="small"
              type="warning"
              plain
              @click="openAbnormal(record)"
            >
              登记异常
            </el-button>
            <el-button size="small" text @click="router.push(`/items/${record.itemId}`)">
              查看物品
            </el-button>
          </div>
        </article>
        <EmptyState
          v-if="!borrows.length"
          title="还没有借用记录"
          description="去物品广场看看，找一件心仪的闲置开始第一次借用。"
        >
          <el-button type="primary" @click="router.push('/items')">去逛逛</el-button>
        </EmptyState>
        <div v-if="borrowTotal > PAGE_SIZE" class="list-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="borrowTotal"
            :page-size="PAGE_SIZE"
            :current-page="borrowPage"
            @current-change="changeBorrowPage"
          />
        </div>
      </section>

      <section v-else-if="activeTab === 'owner'" class="list">
        <article v-for="record in ownerBorrows" :key="record.id" class="record gl-card fade-up">
          <div class="record-cover">
            <img v-if="record.coverImage" :src="record.coverImage" :alt="record.itemTitle" />
            <el-icon v-else :size="22"><Picture /></el-icon>
          </div>
          <div class="record-main">
            <div class="record-head">
              <h4>{{ record.itemTitle }}</h4>
              <StatusTag kind="borrow" :value="record.status" />
            </div>
            <p class="record-sub">借用人 {{ record.borrowerName }}</p>
            <div class="range">
              <el-icon><Calendar /></el-icon>
              {{ formatDateTime(record.startTime) }} → {{ formatDateTime(record.endTime) }}
              <em v-if="record.overdue">逾期 {{ record.overdueDays }} 天</em>
            </div>
            <p v-if="record.handoverLocation" class="remark">取还地点：{{ record.handoverLocation }}</p>
            <p v-if="record.handoverCode" class="remark">交接码：{{ record.handoverCode }}</p>
            <p v-if="record.remark" class="remark">备注：{{ record.remark }}</p>
          </div>
          <div class="record-actions">
            <el-button v-if="record.canLend" size="small" type="primary" @click="lend(record)">
              确认借出
            </el-button>
            <el-button v-if="record.status === 0" size="small" plain @click="reject(record)">
              驳回
            </el-button>
            <el-button v-if="record.canRequestReturn" size="small" type="success" @click="requestReturn(record)">
              确认归还
            </el-button>
            <el-button v-if="record.canReportAbnormal" size="small" type="warning" plain @click="openAbnormal(record)">
              登记异常
            </el-button>
          </div>
        </article>
        <EmptyState
          v-if="!ownerBorrows.length"
          title="暂无出借请求"
          description="当其他同学预约你的物品后，会在这里显示并等待你确认。"
        />
        <div v-if="ownerTotal > PAGE_SIZE" class="list-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="ownerTotal"
            :page-size="PAGE_SIZE"
            :current-page="ownerPage"
            @current-change="changeOwnerPage"
          />
        </div>
      </section>

      <section v-else-if="activeTab === 'items'" class="item-list">
        <article v-for="item in myItems" :key="item.id" class="item-row gl-card fade-up">
          <div class="row-cover">
            <img v-if="item.coverImage" :src="item.coverImage" :alt="item.title" />
            <el-icon v-else :size="22"><Picture /></el-icon>
          </div>
          <div class="row-main">
            <div class="record-head">
              <h4>{{ item.title }}</h4>
              <StatusTag kind="item" :value="item.status" />
            </div>
            <div class="row-meta">
              <span>{{ item.categoryName }}</span>
              <span>押金 {{ formatCurrency(item.deposit) }}</span>
              <span>借出 {{ item.borrowCount }} 次</span>
              <span>发布 {{ formatDateTime(item.createTime) }}</span>
            </div>
          </div>
          <div class="row-actions">
            <el-button v-if="item.status !== 2" size="small" :icon="Edit" @click="openEdit(item)">编辑</el-button>
            <el-button
              v-if="item.status !== 2 && item.status !== 3"
              size="small"
              :icon="RefreshRight"
              @click="offShelf(item)"
            >
              下架
            </el-button>
            <el-button size="small" type="danger" plain :icon="Delete" @click="removeItem(item)">
              删除
            </el-button>
          </div>
        </article>
        <EmptyState
          v-if="!myItems.length"
          title="还没有发布闲置"
          description="把宿舍里闲置的相机、教材、球拍分享出来，让它继续被需要。"
        >
          <el-button type="primary" @click="activeTab = 'publish'">发布第一件闲置</el-button>
        </EmptyState>
        <div v-if="itemTotal > PAGE_SIZE" class="list-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="itemTotal"
            :page-size="PAGE_SIZE"
            :current-page="itemPage"
            @current-change="changeItemPage"
          />
        </div>
      </section>

      <section v-else-if="activeTab === 'review'" class="list">
        <article v-for="item in reviews" :key="item.borrowId" class="record gl-card fade-up">
          <div class="record-cover">
            <img v-if="item.itemCover" :src="item.itemCover" :alt="item.itemTitle" />
            <el-icon v-else :size="22"><Picture /></el-icon>
          </div>
          <div class="record-main">
            <div class="record-head">
              <h4>{{ item.itemTitle }}</h4>
              <el-tag type="success" effect="light" round size="small">待评价</el-tag>
            </div>
            <p class="record-sub">评价对象 {{ item.targetUserName }}</p>
            <p class="remark">归还于 {{ formatDateTime(item.actualReturnTime) }}</p>
          </div>
          <div class="record-actions">
            <el-button size="small" type="primary" @click="openReview(item)">评价</el-button>
          </div>
        </article>
        <EmptyState
          v-if="!reviews.length"
          title="没有待评价记录"
          description="归还完成的借用可以互相评价，帮助建立更可信的共享环境。"
        />
        <div v-if="reviewTotal > PAGE_SIZE" class="list-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="reviewTotal"
            :page-size="PAGE_SIZE"
            :current-page="reviewPage"
            @current-change="changeReviewPage"
          />
        </div>
      </section>

      <section v-else-if="activeTab === 'received'" class="list">
        <article v-for="review in receivedReviews" :key="review.id" class="review-card gl-card fade-up">
          <div class="review-head">
            <el-avatar :size="36">{{ review.reviewerName?.slice(0, 1) }}</el-avatar>
            <div>
              <strong>{{ review.reviewerName }}</strong>
              <p>{{ review.itemTitle || '借用评价' }} · {{ formatDateTime(review.createTime) }}</p>
            </div>
            <el-rate :model-value="review.rating" disabled />
          </div>
          <p class="review-content">{{ review.content || '对方未填写文字评价' }}</p>
        </article>
        <EmptyState
          v-if="!receivedReviews.length"
          title="还没有收到评价"
          description="完成一次借用并归还后，对方可以评价你。"
        />
        <div v-if="receivedTotal > PAGE_SIZE" class="list-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="receivedTotal"
            :page-size="PAGE_SIZE"
            :current-page="receivedPage"
            @current-change="changeReceivedPage"
          />
        </div>
      </section>

      <section v-else class="list">
        <article v-for="record in abnormals" :key="record.id" class="abnormal gl-card fade-up">
          <div class="abnormal-head">
            <div class="abnormal-title">
              <el-tag :type="record.type === 3 ? 'warning' : 'danger'" effect="light" round size="small">
                {{ record.typeDesc }}
              </el-tag>
              <h4>{{ record.itemTitle }}</h4>
            </div>
            <el-tag :type="record.handleStatus === 1 ? 'success' : 'warning'" effect="plain" round size="small">
              {{ record.handleStatusDesc }}
            </el-tag>
          </div>
          <p class="abnormal-desc">{{ record.description }}</p>
          <p v-if="record.handleRemark" class="remark success">处理说明：{{ record.handleRemark }}</p>
          <span class="abnormal-time">登记于 {{ formatDateTime(record.createTime) }}</span>
        </article>
        <EmptyState
          v-if="!abnormals.length"
          title="没有异常记录"
          description="借用过程中如遇损坏、丢失或逾期，可在记录中登记异常。"
        />
        <div v-if="abnormalTotal > PAGE_SIZE" class="list-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="abnormalTotal"
            :page-size="PAGE_SIZE"
            :current-page="abnormalPage"
            @current-change="changeAbnormalPage"
          />
        </div>
      </section>
    </template>

    <ItemFormDialog v-model="editVisible" :item="editTarget" @saved="reloadAll" />
    <AbnormalDialog
      v-model="abnormalVisible"
      :borrow-id="abnormalBorrowId"
      :item-title="abnormalTitle"
      @success="reloadAll"
    />

    <el-dialog v-model="reviewVisible" title="评价借用" width="440px" :close-on-click-modal="false">
      <p class="review-target">
        《{{ reviewTarget?.itemTitle }}》 · 评价对象 {{ reviewTarget?.targetUserName }}
      </p>
      <div class="review-rating">
        <span>综合评分</span>
        <el-rate v-model="reviewForm.rating" :max="5" />
      </div>
      <el-input
        v-model="reviewForm.content"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="说说这次借用体验，例如：物品状态、沟通情况、是否按时归还"
      />
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewSubmitting" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.stat-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 14px;
  margin-bottom: 22px;
}

.mini-card {
  padding: 16px 18px;
  border-radius: 16px;
  background: #fff;
  border: 1px solid var(--gl-border);
  box-shadow: var(--gl-shadow-sm);
  display: flex;
  flex-direction: column;
  gap: 2px;
  border-left: 4px solid var(--gl-primary);
}

.mini-card span {
  color: var(--gl-text-2);
  font-size: 12px;
}

.mini-card strong {
  font-size: 24px;
  letter-spacing: -0.03em;
}

.mini-card.amber {
  border-left-color: var(--gl-accent);
}
.mini-card.blue {
  border-left-color: #3b82f6;
}
.mini-card.rose {
  border-left-color: #ef4444;
}
.mini-card.green {
  border-left-color: #10b981;
}

.tabs {
  display: flex;
  gap: 6px;
  padding: 5px;
  background: #edf4f1;
  border-radius: 999px;
  margin-bottom: 18px;
  overflow-x: auto;
  width: fit-content;
  max-width: 100%;
}

.tab {
  border: none;
  background: transparent;
  padding: 9px 16px;
  border-radius: 999px;
  color: var(--gl-text-2);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.2s ease;
}

.tab span {
  margin-left: 6px;
  font-size: 11px;
  color: var(--gl-muted);
}

.tab.active {
  background: #fff;
  color: var(--gl-primary-dark);
  box-shadow: 0 6px 14px rgba(16, 35, 28, 0.08);
}

.tab.action {
  color: var(--gl-primary);
}

.tab.action.active {
  background: var(--gl-primary);
  color: #fff;
  box-shadow: 0 6px 14px rgba(14, 159, 110, 0.28);
}

.loading-card {
  padding: 22px;
}

.publish-panel {
  padding: 24px;
}

.list-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  color: var(--gl-muted);
  font-size: 12px;
}

.review-card {
  padding: 16px 18px;
}

.review-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.review-head div {
  flex: 1;
}

.review-head strong {
  font-size: 13px;
}

.review-head p {
  margin-top: 2px;
  color: var(--gl-muted);
  font-size: 11px;
}

.review-content {
  margin-top: 10px;
  color: var(--gl-text-2);
  font-size: 13px;
  line-height: 1.7;
}

.review-target {
  color: var(--gl-text-2);
  font-size: 13px;
  margin-bottom: 12px;
}

.review-rating {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 14px;
}

.review-rating span {
  color: var(--gl-text-2);
  font-size: 13px;
}

.list,
.item-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.list-pager {
  display: flex;
  justify-content: center;
  margin-top: 6px;
}

.record {
  display: grid;
  grid-template-columns: 82px 1fr auto;
  gap: 16px;
  padding: 14px 18px;
  align-items: center;
}

.record-cover,
.row-cover {
  width: 82px;
  height: 70px;
  border-radius: 12px;
  overflow: hidden;
  background: var(--gl-surface-soft);
  display: grid;
  place-items: center;
  color: var(--gl-primary-dark);
}

.record-cover img,
.row-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.record-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.record-head h4 {
  font-size: 15px;
  letter-spacing: -0.01em;
}

.record-sub {
  color: var(--gl-muted);
  font-size: 12px;
  margin-top: 2px;
}

.range {
  margin-top: 6px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--gl-text-2);
  background: #f5f9f7;
  padding: 4px 10px;
  border-radius: 999px;
}

.range em {
  font-style: normal;
  color: #ef4444;
  font-weight: 600;
}

.remark {
  margin-top: 6px;
  font-size: 12px;
  color: var(--gl-text-2);
}

.remark.danger {
  color: #b91c1c;
}

.remark.success {
  color: #0b7a55;
}

.record-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-end;
  max-width: 260px;
}

.item-row {
  display: grid;
  grid-template-columns: 74px 1fr auto;
  gap: 16px;
  align-items: center;
  padding: 14px 18px;
}

.row-cover {
  width: 74px;
  height: 62px;
}

.row-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 6px;
  color: var(--gl-muted);
  font-size: 12px;
}

.row-actions {
  display: flex;
  gap: 8px;
}

.abnormal {
  padding: 18px 20px;
}

.abnormal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.abnormal-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.abnormal-title h4 {
  font-size: 15px;
}

.abnormal-desc {
  margin-top: 10px;
  color: var(--gl-text-2);
  font-size: 13px;
  line-height: 1.7;
}

.abnormal-time {
  display: inline-block;
  margin-top: 8px;
  color: var(--gl-muted);
  font-size: 11px;
}

@media (max-width: 860px) {
  .stat-row {
    grid-template-columns: repeat(2, 1fr);
  }

  .record,
  .item-row {
    grid-template-columns: 70px 1fr;
  }

  .record-actions,
  .row-actions {
    grid-column: 1 / -1;
    justify-content: flex-start;
    max-width: none;
  }
}
</style>
