<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import PageHeader from '@/components/PageHeader.vue'
import { pageAllBorrowsApi } from '@/api/borrow'
import {
  confirmHandover,
  listHandoverStaff,
  listHandoverStaffStats,
  pageHandoverHistory,
  reportHandoverAbnormal,
  saveHandoverStaff,
} from '@/api/handover'
import type { HandoverRecord, HandoverStaff, HandoverStaffStat } from '@/api/handover'
import type { BorrowRecord } from '@/types/borrow'
import { formatDateTime } from '@/utils/format'

type Tab = 'lend' | 'borrowed' | 'return' | 'history' | 'staff' | 'stats'
type Action = 'LEND' | 'RETURN'
const router = useRouter()
const userStore = useUserStore()
const tab = ref<Tab>('lend')
const loading = ref(false)
const saving = ref(false)
const page = ref(1)
const pageSize = 10
const total = ref(0)
const borrows = ref<BorrowRecord[]>([])
const history = ref<HandoverRecord[]>([])
const staff = ref<HandoverStaff[]>([])
const staffStats = ref<HandoverStaffStat[]>([])
const activeStaff = computed(() => staff.value.filter((person) => person.status === 1))

const staffDialog = ref(false)
const editingStaffId = ref<number>()
const staffForm = reactive({ name: '', station: '', status: 1 })
const handoverDialog = ref(false)
const abnormalDialog = ref(false)
const abnormalForm = reactive<{ staffId?: number; type: number; description: string }>({
  staffId: undefined, type: 1, description: '',
})
const selectedBorrow = ref<BorrowRecord | null>(null)
const selectedAction = ref<Action>('LEND')
const handoverForm = reactive<{ staffId?: number; conditionNote: string; handoverCode: string }>({
  staffId: undefined,
  conditionNote: '',
  handoverCode: '',
})

async function loadStaff() {
  staff.value = await listHandoverStaff()
}

let loadVersion = 0
async function loadPage() {
  const version = ++loadVersion
  const currentTab = tab.value
  loading.value = true
  try {
    if (currentTab === 'lend' || currentTab === 'borrowed' || currentTab === 'return') {
      const status = currentTab === 'lend' ? 0 : currentTab === 'borrowed' ? 1 : 5
      const result = await pageAllBorrowsApi({ page: page.value, pageSize, status })
      if (version !== loadVersion) return
      borrows.value = result.records
      total.value = result.total
    } else if (currentTab === 'history') {
      const result = await pageHandoverHistory(page.value, pageSize)
      if (version !== loadVersion) return
      history.value = result.records
      total.value = result.total
    } else if (currentTab === 'stats') {
      staffStats.value = await listHandoverStaffStats()
      if (version !== loadVersion) return
      total.value = staffStats.value.length
    } else {
      await loadStaff()
      if (version !== loadVersion) return
      total.value = staff.value.length
    }
  } finally {
    if (version === loadVersion) loading.value = false
  }
}

watch(tab, () => {
  page.value = 1
  total.value = 0
  loadPage()
})

function changePage(value: number) {
  page.value = value
  loadPage()
}

function openStaff(person?: HandoverStaff) {
  editingStaffId.value = person?.id
  Object.assign(staffForm, { name: person?.name || '', station: person?.station || '', status: person?.status ?? 1 })
  staffDialog.value = true
}

async function submitStaff() {
  if (!staffForm.name.trim() || !staffForm.station.trim()) {
    ElMessage.warning('请填写交接员姓名和服务站')
    return
  }
  saving.value = true
  try {
    await saveHandoverStaff({ ...staffForm, name: staffForm.name.trim(), station: staffForm.station.trim() }, editingStaffId.value)
    staffDialog.value = false
    ElMessage.success('交接员档案已保存')
    await loadStaff()
    total.value = staff.value.length
  } finally {
    saving.value = false
  }
}

async function openHandover(row: BorrowRecord) {
  await loadStaff()
  if (!activeStaff.value.length) {
    ElMessage.warning('请先在交接员档案中添加并启用交接员')
    tab.value = 'staff'
    return
  }
  selectedBorrow.value = row
  selectedAction.value = tab.value === 'lend' ? 'LEND' : 'RETURN'
  Object.assign(handoverForm, { staffId: undefined, conditionNote: '', handoverCode: '' })
  handoverDialog.value = true
}

async function submitHandover() {
  const row = selectedBorrow.value
  if (!row || handoverForm.staffId == null || !handoverForm.conditionNote.trim()) {
    ElMessage.warning('请选择交接员并填写物品检查情况')
    return
  }
  if (selectedAction.value === 'RETURN' && row.handoverCode && !/^\d{6}$/.test(handoverForm.handoverCode)) {
    ElMessage.warning('请输入 6 位交接码')
    return
  }
  saving.value = true
  try {
    await confirmHandover(row.id, selectedAction.value, {
      staffId: handoverForm.staffId,
      conditionNote: handoverForm.conditionNote.trim(),
      handoverCode: selectedAction.value === 'RETURN' ? handoverForm.handoverCode.trim() || undefined : undefined,
    })
    handoverDialog.value = false
    ElMessage.success('交接结果已记录')
    await loadPage()
  } finally {
    saving.value = false
  }
}

async function openAbnormal(row: BorrowRecord) {
  await loadStaff()
  if (!activeStaff.value.length) {
    ElMessage.warning('请先在交接员档案中添加并启用交接员')
    tab.value = 'staff'
    return
  }
  selectedBorrow.value = row
  Object.assign(abnormalForm, { staffId: undefined, type: 1, description: '' })
  abnormalDialog.value = true
}

async function submitAbnormal() {
  if (!selectedBorrow.value || abnormalForm.staffId == null || !abnormalForm.description.trim()) {
    ElMessage.warning('请选择交接员并填写异常情况')
    return
  }
  saving.value = true
  try {
    await reportHandoverAbnormal(selectedBorrow.value.id, {
      staffId: abnormalForm.staffId, type: abnormalForm.type, description: abnormalForm.description.trim(),
    })
    abnormalDialog.value = false
    ElMessage.success('异常已提交，等待管理员处理')
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadPage()
  loadStaff()
})
</script>

<template>
  <div class="page-shell">
    <PageHeader eyebrow="HANDOVER DESK" title="交接工作台" subtitle="维护校园服务站交接员档案，登记借出、归还时的物品检查结果。">
      <el-button v-if="userStore.isAdmin" @click="router.push({ path: '/records', query: { tab: 'abnormal' } })">处理异常</el-button>
    </PageHeader>
    <el-card class="desk-card" shadow="never">
      <el-tabs v-model="tab">
        <el-tab-pane label="待借出" name="lend" />
        <el-tab-pane label="借用中" name="borrowed" />
        <el-tab-pane label="待确认归还" name="return" />
        <el-tab-pane label="交接记录" name="history" />
        <el-tab-pane label="交接员档案" name="staff" />
        <el-tab-pane label="绩效统计" name="stats" />
      </el-tabs>

      <template v-if="tab === 'lend' || tab === 'borrowed' || tab === 'return'">
        <el-alert
          class="notice" type="info" :closable="false" show-icon
          :title="userStore.isAdmin ? '管理员可在此代交接员登记结果。请确认实物交接完成后再提交。' : '请确认实物交接完成后再登记。'"
        />
        <el-table v-loading="loading" :data="borrows" empty-text="暂无待交接记录">
          <el-table-column prop="itemTitle" label="物品" min-width="150" />
          <el-table-column prop="ownerName" label="物主" min-width="100" />
          <el-table-column prop="borrowerName" label="借用人" min-width="100" />
          <el-table-column prop="handoverLocation" label="交接地点" min-width="130" />
          <el-table-column prop="startTime" label="预约开始" min-width="150" />
          <el-table-column prop="endTime" label="预约结束" min-width="150" />
          <el-table-column label="操作" :width="tab === 'return' ? 200 : 125" fixed="right">
            <template #default="{ row }">
              <el-button
                v-if="tab !== 'borrowed'" link type="primary" :disabled="tab === 'lend' ? !row.canLend : !row.canReturn"
                @click="openHandover(row)"
              >{{ tab === 'lend' ? '登记借出' : '登记归还' }}</el-button>
              <el-button v-if="tab !== 'lend'" link type="warning" @click="openAbnormal(row)">上报异常</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <template v-else-if="tab === 'history'">
        <el-table v-loading="loading" :data="history" empty-text="暂无交接记录">
          <el-table-column prop="borrowId" label="借用编号" width="100" />
          <el-table-column prop="itemTitle" label="物品" min-width="140" />
          <el-table-column label="交接类型" width="100">
            <template #default="{ row }"><el-tag :type="row.action === 'LEND' ? 'primary' : 'success'">{{ row.action === 'LEND' ? '借出' : '归还' }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="staffName" label="交接员" min-width="100" />
          <el-table-column prop="station" label="服务站" min-width="130" />
          <el-table-column prop="conditionNote" label="检查情况" min-width="180" />
          <el-table-column label="登记时间" min-width="165">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
        </el-table>
      </template>

      <template v-else-if="tab === 'stats'">
        <el-alert class="notice" type="info" :closable="false" show-icon
          title="统计每位交接员的借出/归还登记次数与异常登记次数，异常上报率 = 异常次数 ÷ 交接登记次数。" />
        <el-table v-loading="loading" :data="staffStats" empty-text="暂无交接员统计">
          <el-table-column prop="name" label="姓名" min-width="110" />
          <el-table-column prop="station" label="服务站" min-width="150" />
          <el-table-column label="档案状态" width="100">
            <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="lendCount" label="登记借出" width="100" />
          <el-table-column prop="returnCount" label="登记归还" width="100" />
          <el-table-column prop="abnormalCount" label="登记异常" width="100" />
          <el-table-column label="异常上报率" width="120">
            <template #default="{ row }">{{ Math.round(row.abnormalRate * 100) }}%</template>
          </el-table-column>
        </el-table>
      </template>

      <template v-else>
        <div class="staff-actions"><span>停用后保留历史交接记录。</span><el-button type="primary" @click="openStaff()">新增交接员</el-button></div>
        <el-table v-loading="loading" :data="staff" empty-text="暂无交接员，请先新增档案">
          <el-table-column prop="name" label="姓名" min-width="120" />
          <el-table-column prop="station" label="服务站" min-width="180" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag></template>
          </el-table-column>
          <el-table-column label="操作" width="100"><template #default="{ row }"><el-button link type="primary" @click="openStaff(row)">编辑</el-button></template></el-table-column>
        </el-table>
      </template>

      <el-pagination
        v-if="tab !== 'staff' && tab !== 'stats' && total > pageSize" class="pagination" layout="total, prev, pager, next"
        :current-page="page" :page-size="pageSize" :total="total" @current-change="changePage"
      />
    </el-card>

    <el-dialog v-model="staffDialog" :title="editingStaffId == null ? '新增交接员' : '编辑交接员'" width="min(460px, 92vw)">
      <el-form label-position="top" @submit.prevent="submitStaff">
        <el-form-item label="交接员姓名" required><el-input v-model="staffForm.name" maxlength="50" /></el-form-item>
        <el-form-item label="校园服务站" required><el-input v-model="staffForm.station" maxlength="100" placeholder="例如东校区服务站" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="staffForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="staffDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="submitStaff">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="handoverDialog" :title="selectedAction === 'LEND' ? '登记借出' : '登记归还'" width="min(480px, 92vw)">
      <p class="item-name">物品：{{ selectedBorrow?.itemTitle }}</p>
      <el-form label-position="top" @submit.prevent="submitHandover">
        <el-form-item label="交接员" required>
          <el-select v-model="handoverForm.staffId" placeholder="选择交接员" style="width: 100%">
            <el-option v-for="person in activeStaff" :key="person.id" :value="person.id" :label="`${person.name} · ${person.station}`" />
          </el-select>
        </el-form-item>
        <el-form-item label="物品检查情况" required>
          <el-input v-model="handoverForm.conditionNote" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="记录外观、配件及发现的问题" />
        </el-form-item>
        <el-form-item v-if="selectedAction === 'RETURN' && selectedBorrow?.handoverCode" label="交接码" required>
          <el-input v-model="handoverForm.handoverCode" maxlength="6" placeholder="输入借用双方提供的 6 位交接码" />
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="handoverDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="submitHandover">确认登记</el-button></template>
    </el-dialog>

    <el-dialog v-model="abnormalDialog" title="登记交接异常" width="min(480px, 92vw)">
      <p class="item-name">物品：{{ selectedBorrow?.itemTitle }}</p>
      <el-form label-position="top" @submit.prevent="submitAbnormal">
        <el-form-item label="交接员" required>
          <el-select v-model="abnormalForm.staffId" placeholder="选择交接员" style="width: 100%">
            <el-option v-for="person in activeStaff" :key="person.id" :value="person.id" :label="`${person.name} · ${person.station}`" />
          </el-select>
        </el-form-item>
        <el-form-item label="异常类型" required>
          <el-select v-model="abnormalForm.type" style="width: 100%">
            <el-option label="损坏" :value="1" /><el-option label="丢失" :value="2" />
            <el-option label="逾期" :value="3" /><el-option label="其他" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="异常情况" required>
          <el-input v-model="abnormalForm.description" type="textarea" :rows="4" maxlength="800" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="abnormalDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="submitAbnormal">提交上报</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.desk-card { border-radius: 16px; }
.notice { margin: 4px 0 18px; }
.staff-actions { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin: 4px 0 16px; color: var(--gl-text-2); }
.pagination { display: flex; justify-content: flex-end; margin-top: 18px; }
.item-name { margin-bottom: 16px; font-weight: 600; }
</style>
