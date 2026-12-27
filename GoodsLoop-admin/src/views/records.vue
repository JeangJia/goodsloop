<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { Download, View } from '@element-plus/icons-vue'
import { lendBorrowApi, pageAllBorrowsApi, returnBorrowApi } from '@/api/borrow'
import { handleAbnormalApi, pageAllAbnormalApi } from '@/api/abnormal'
import type { AbnormalQuery, AbnormalRecord, BorrowQuery, BorrowRecord } from '@/types/borrow'
import { abnormalTypeMeta, formatDateTime, handleStatusMeta } from '@/utils/format'
import { confirmAction, promptAction } from '@/utils/dialog'
import { downloadFile } from '@/utils/download'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()

function queryNumber(value: unknown, fallback: number | '' = ''): number | '' {
  const raw = Array.isArray(value) ? value[0] : value
  if (raw === undefined || raw === null || raw === '') {
    return fallback
  }
  const parsed = Number(raw)
  return Number.isFinite(parsed) ? parsed : fallback
}

function parseImages(value?: string) {
  return value
    ? value.split(',').map((url) => url.trim()).filter(Boolean)
    : []
}

const activeTab = ref<'borrow' | 'abnormal'>(route.query.tab === 'abnormal' ? 'abnormal' : 'borrow')

const borrowLoading = ref(false)
const borrows = ref<BorrowRecord[]>([])
const borrowTotal = ref(0)
const borrowQuery = reactive<BorrowQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  status: queryNumber(route.query.status),
})
const dateRange = ref<string[]>([])
const detailVisible = ref(false)
const detailRecord = ref<BorrowRecord | null>(null)

const abnormalLoading = ref(false)
const abnormals = ref<AbnormalRecord[]>([])
const abnormalTotal = ref(0)
const abnormalQuery = reactive<AbnormalQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  type: '',
  handleStatus: queryNumber(route.query.handleStatus),
})
const handleVisible = ref(false)
const handleRemark = ref('')
const handleTarget = ref<AbnormalRecord | null>(null)
const handleResponsibleUserId = ref<number | null>(null)

async function loadBorrows() {
  borrowLoading.value = true
  try {
    if (dateRange.value?.length === 2) {
      borrowQuery.startDate = dateRange.value[0]
      borrowQuery.endDate = dateRange.value[1]
    } else {
      borrowQuery.startDate = undefined
      borrowQuery.endDate = undefined
    }
    const result = await pageAllBorrowsApi({ ...borrowQuery })
    borrows.value = result.records
    borrowTotal.value = result.total
  } finally {
    borrowLoading.value = false
  }
}

function searchBorrows() {
  borrowQuery.page = 1
  loadBorrows()
}

function exportBorrows() {
  const params: Record<string, unknown> = {}
  if (borrowQuery.status !== '') params.status = borrowQuery.status
  if (borrowQuery.keyword) params.keyword = borrowQuery.keyword
  if (dateRange.value?.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  }
  downloadFile('/admin/borrow/export', params)
}

function changeBorrowPage(page: number) {
  borrowQuery.page = page
  loadBorrows()
}

async function loadAbnormals() {
  abnormalLoading.value = true
  try {
    const result = await pageAllAbnormalApi({ ...abnormalQuery })
    abnormals.value = result.records
    abnormalTotal.value = result.total
  } finally {
    abnormalLoading.value = false
  }
}

function searchAbnormals() {
  abnormalQuery.page = 1
  loadAbnormals()
}

function changeAbnormalPage(page: number) {
  abnormalQuery.page = page
  loadAbnormals()
}

function openDetail(row: BorrowRecord) {
  detailRecord.value = row
  detailVisible.value = true
}

async function lend(row: BorrowRecord) {
  const confirmed = await confirmAction(`确认将「${row.itemTitle}」标记为已借出？`, '确认借出', {
    confirmButtonText: '确认借出',
    type: 'info',
  })
  if (!confirmed) {
    return
  }
  await lendBorrowApi(row.id)
  ElMessage.success('已确认借出')
  await loadBorrows()
}

async function confirmReturn(row: BorrowRecord) {
  const confirmed = await confirmAction(
    row.handoverCode
      ? `确认「${row.itemTitle}」已归还？请先核对交接码。`
      : `确认「${row.itemTitle}」已归还？`,
    '确认归还',
    { confirmButtonText: '确认归还', type: 'info' },
  )
  if (!confirmed) {
    return
  }
  let handoverCode: string | undefined
  if (row.handoverCode) {
    const input = await promptAction('请输入借用双方提供的 6 位交接码', '核对交接码', '6 位交接码')
    if (!input) {
      return
    }
    handoverCode = input
  }
  await returnBorrowApi(row.id, handoverCode)
  ElMessage.success('已确认归还')
  await loadBorrows()
}

function openHandle(row: AbnormalRecord) {
  handleTarget.value = row
  handleRemark.value = row.handleRemark || ''
  handleResponsibleUserId.value = row.responsibleUserId ?? null
  handleVisible.value = true
}

async function submitHandle() {
  if (!handleRemark.value.trim()) {
    ElMessage.warning('请填写处理说明')
    return
  }
  if (!handleTarget.value) {
    return
  }
  await handleAbnormalApi({
    id: handleTarget.value.id,
    handleRemark: handleRemark.value.trim(),
    responsibleUserId: handleResponsibleUserId.value ?? undefined,
  })
  ElMessage.success('异常已处理')
  handleVisible.value = false
  await loadAbnormals()
}

onMounted(() => {
  loadBorrows()
  loadAbnormals()
})
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="ADMIN · RECORDS"
      title="借用记录"
      subtitle="查询全平台预约与借用流水，处理逾期与异常登记。"
    />

    <div class="tabs">
      <button type="button" class="tab" :class="{ active: activeTab === 'borrow' }" @click="activeTab = 'borrow'">
        借用记录
        <span>{{ borrowTotal }}</span>
      </button>
      <button type="button" class="tab" :class="{ active: activeTab === 'abnormal' }" @click="activeTab = 'abnormal'">
        异常记录
        <span>{{ abnormalTotal }}</span>
      </button>
    </div>

    <template v-if="activeTab === 'borrow'">
      <section class="filter-bar gl-card">
        <el-input
          v-model="borrowQuery.keyword"
          placeholder="物品 / 借用人 / 物主"
          clearable
          style="width: 210px"
          @keyup.enter="searchBorrows"
        />
        <el-select v-model="borrowQuery.status" placeholder="全部状态" style="width: 140px">
          <el-option label="全部状态" value="" />
          <el-option label="待借出" :value="0" />
          <el-option label="借用中" :value="1" />
          <el-option label="已归还" :value="2" />
          <el-option label="已取消" :value="3" />
          <el-option label="已驳回" :value="4" />
          <el-option label="待确认归还" :value="5" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 250px"
          @change="searchBorrows"
        />
        <el-button type="primary" @click="searchBorrows">查询</el-button>
        <el-button @click="borrowQuery.keyword = ''; borrowQuery.status = ''; dateRange = []; searchBorrows()">
          重置
        </el-button>
        <el-button :icon="Download" @click="exportBorrows">导出 CSV</el-button>
      </section>

      <el-table v-loading="borrowLoading" :data="borrows" row-key="id" class="table">
        <el-table-column label="物品" min-width="220">
          <template #default="{ row }">
            <div class="item-cell">
              <div class="thumb">
                <img v-if="row.coverImage" :src="row.coverImage" :alt="row.itemTitle" />
                <el-icon v-else><Picture /></el-icon>
              </div>
              <strong>{{ row.itemTitle }}</strong>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="borrowerName" label="借用人" width="100" />
        <el-table-column prop="ownerName" label="物主" width="100" />
        <el-table-column label="借用时段" width="250">
          <template #default="{ row }">
            <div class="range-cell">
              <span>{{ formatDateTime(row.startTime) }}</span>
              <span class="dim">→ {{ formatDateTime(row.endTime) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="150">
          <template #default="{ row }">
            <div class="status-cell">
              <StatusTag kind="borrow" :value="row.status" />
              <el-tag v-if="row.overdue" type="danger" effect="light" round size="small">
                逾期 {{ row.overdueDays }} 天
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="交接" min-width="120">
          <template #default="{ row }">
            <div class="handover-cell">
              <span v-if="row.handoverLocation">{{ row.handoverLocation }}</span>
              <strong v-if="row.handoverCode">{{ row.handoverCode }}</strong>
              <span v-if="!row.handoverLocation && !row.handoverCode" class="dim">--</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text :icon="View" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.canLend" size="small" type="primary" @click="lend(row)">确认借出</el-button>
            <el-button v-if="row.canReturn" size="small" type="success" @click="confirmReturn(row)">
              确认归还
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyState title="暂无借用记录" description="调整筛选条件后再试。" />
        </template>
      </el-table>

      <div v-if="borrowTotal > (borrowQuery.pageSize || 10)" class="pager">
        <el-pagination
          background
          layout="prev, pager, next, total"
          :total="borrowTotal"
          :page-size="borrowQuery.pageSize"
          :current-page="borrowQuery.page"
          @current-change="changeBorrowPage"
        />
      </div>
    </template>

    <template v-else>
      <section class="filter-bar gl-card">
        <el-input
          v-model="abnormalQuery.keyword"
          placeholder="物品 / 上报人"
          clearable
          style="width: 210px"
          @keyup.enter="searchAbnormals"
        />
        <el-select v-model="abnormalQuery.type" placeholder="全部类型" style="width: 130px">
          <el-option label="全部类型" value="" />
          <el-option label="损坏" :value="1" />
          <el-option label="丢失" :value="2" />
          <el-option label="逾期" :value="3" />
          <el-option label="其他" :value="4" />
        </el-select>
        <el-select v-model="abnormalQuery.handleStatus" placeholder="全部状态" style="width: 130px">
          <el-option label="全部状态" value="" />
          <el-option label="待处理" :value="0" />
          <el-option label="已处理" :value="1" />
        </el-select>
        <el-button type="primary" @click="searchAbnormals">查询</el-button>
        <el-button @click="abnormalQuery.keyword = ''; abnormalQuery.type = ''; abnormalQuery.handleStatus = ''; searchAbnormals()">
          重置
        </el-button>
      </section>

      <el-table v-loading="abnormalLoading" :data="abnormals" row-key="id" class="table">
        <el-table-column prop="itemTitle" label="物品" min-width="160" />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="abnormalTypeMeta(row.type).type" effect="light" round size="small">
              {{ abnormalTypeMeta(row.type).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reporterName" label="上报人" width="100" />
        <el-table-column label="责任方" width="110">
          <template #default="{ row }">
            <span v-if="row.responsibleUserName">{{ row.responsibleUserName }}</span>
            <span v-else class="dim">未判定</span>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="异常描述" min-width="240" show-overflow-tooltip />
        <el-table-column label="图片" width="90">
          <template #default="{ row }">
            <div v-if="parseImages(row.images).length" class="evidence-cell">
              <el-image
                :src="parseImages(row.images)[0]"
                :preview-src-list="parseImages(row.images)"
                fit="cover"
                class="evidence-thumb"
              />
              <span v-if="parseImages(row.images).length > 1" class="dim">
                +{{ parseImages(row.images).length - 1 }}
              </span>
            </div>
            <span v-else class="dim">--</span>
          </template>
        </el-table-column>
        <el-table-column label="处理状态" width="110">
          <template #default="{ row }">
            <el-tag :type="handleStatusMeta(row.handleStatus).type" effect="plain" round size="small">
              {{ handleStatusMeta(row.handleStatus).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="登记时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.handleStatus === 0" size="small" type="primary" @click="openHandle(row)">
              处理
            </el-button>
            <span v-else class="dim">已归档</span>
          </template>
        </el-table-column>
        <template #empty>
          <EmptyState title="暂无异常记录" description="借用过程平稳，没有需要处理的异常。" />
        </template>
      </el-table>

      <div v-if="abnormalTotal > (abnormalQuery.pageSize || 10)" class="pager">
        <el-pagination
          background
          layout="prev, pager, next, total"
          :total="abnormalTotal"
          :page-size="abnormalQuery.pageSize"
          :current-page="abnormalQuery.page"
          @current-change="changeAbnormalPage"
        />
      </div>
    </template>

    <el-drawer v-model="detailVisible" title="借用记录详情" size="440px">
      <div v-if="detailRecord" class="detail">
        <div class="detail-head">
          <h3>{{ detailRecord.itemTitle }}</h3>
          <StatusTag kind="borrow" :value="detailRecord.status" />
        </div>
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="借用人">{{ detailRecord.borrowerName }}</el-descriptions-item>
          <el-descriptions-item label="物主">{{ detailRecord.ownerName }}</el-descriptions-item>
          <el-descriptions-item label="交接码">{{ detailRecord.handoverCode || '--' }}</el-descriptions-item>
          <el-descriptions-item label="取还地点">{{ detailRecord.handoverLocation || '--' }}</el-descriptions-item>
          <el-descriptions-item label="预约时段">
            {{ formatDateTime(detailRecord.startTime) }} → {{ formatDateTime(detailRecord.endTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="实际归还">{{ formatDateTime(detailRecord.actualReturnTime) }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ formatDateTime(detailRecord.createTime) }}</el-descriptions-item>
        </el-descriptions>
        <div v-if="detailRecord.overdue" class="notice danger">
          已逾期 {{ detailRecord.overdueDays }} 天，系统已自动登记逾期异常。
        </div>
        <div v-if="detailRecord.remark" class="notice">
          <strong>借用备注</strong>
          <p>{{ detailRecord.remark }}</p>
        </div>
        <div v-if="detailRecord.cancelReason" class="notice">
          <strong>取消/驳回原因</strong>
          <p>{{ detailRecord.cancelReason }}</p>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="handleVisible" title="处理异常" width="480px" align-center>
      <p class="handle-hint">
        物品：{{ handleTarget?.itemTitle }} · {{ handleTarget?.typeDesc }}
      </p>
      <div v-if="handleTarget && parseImages(handleTarget.images).length" class="handle-evidence">
        <el-image
          v-for="(url, index) in parseImages(handleTarget.images)"
          :key="url"
          :src="url"
          :preview-src-list="parseImages(handleTarget.images)"
          :initial-index="index"
          fit="cover"
          class="handle-evidence-image"
        />
      </div>
      <el-form label-position="top" class="handle-form">
        <el-form-item label="责任方">
          <el-select v-model="handleResponsibleUserId" clearable placeholder="不判定责任">
            <el-option
              v-if="handleTarget?.borrowerId"
              :label="`借用人：${handleTarget.borrowerName}`"
              :value="handleTarget.borrowerId"
            />
            <el-option
              v-if="handleTarget?.ownerId"
              :label="`物主：${handleTarget.ownerName}`"
              :value="handleTarget.ownerId"
            />
          </el-select>
          <p class="handle-tip">只有判定责任方的已处理异常会计入该用户信用扣分。</p>
        </el-form-item>
      </el-form>
      <el-input
        v-model="handleRemark"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="填写处理结果，例如：双方已协商赔偿，物品已修复"
      />
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" @click="submitHandle">确认处理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.tabs {
  display: flex;
  gap: 6px;
  padding: 5px;
  background: #edf4f1;
  border-radius: 999px;
  margin-bottom: 16px;
  width: fit-content;
}

.handover-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 11px;
}

.handover-cell strong {
  color: var(--gl-primary-dark);
  font-size: 13px;
  letter-spacing: 0.06em;
}

.evidence-cell {
  display: flex;
  align-items: center;
  gap: 4px;
}

.evidence-thumb {
  width: 38px;
  height: 38px;
  border-radius: 8px;
  border: 1px solid var(--gl-border);
}

.handle-evidence {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.handle-evidence-image {
  width: 70px;
  height: 70px;
  border-radius: 10px;
  border: 1px solid var(--gl-border);
}

.tab {
  border: none;
  background: transparent;
  padding: 9px 18px;
  border-radius: 999px;
  color: var(--gl-text-2);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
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
  gap: 10px;
}

.thumb {
  width: 46px;
  height: 40px;
  border-radius: 9px;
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

.item-cell strong {
  font-size: 13px;
}

.range-cell {
  display: flex;
  flex-direction: column;
  font-size: 12px;
}

.status-cell {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.pager {
  margin-top: 20px;
}

.detail {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.detail-head h3 {
  font-size: 17px;
}

.notice {
  padding: 12px 14px;
  border-radius: 12px;
  background: #f6faf8;
  font-size: 12px;
  color: var(--gl-text-2);
}

.notice strong {
  color: var(--gl-text);
}

.notice.danger {
  background: #fff1f2;
  color: #b91c1c;
}

.handle-hint {
  font-size: 13px;
  color: var(--gl-text-2);
  margin-bottom: 12px;
}

.handle-form {
  margin-bottom: 4px;
}

.handle-tip {
  margin-top: 4px;
  color: var(--gl-muted);
  font-size: 11px;
  line-height: 1.5;
}
</style>
