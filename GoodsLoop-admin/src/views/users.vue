<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getUserCreditApi, pageUsersApi, resetUserPasswordApi, updateUserStatusApi } from '@/api/user'
import type { UserCredit, UserQuery, UserVO } from '@/types/user'
import { formatDateTime, roleText } from '@/utils/format'
import { confirmAction } from '@/utils/dialog'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'

const loading = ref(false)
const list = ref<UserVO[]>([])
const total = ref(0)

const query = reactive<UserQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  role: '',
  status: '',
})

const creditVisible = ref(false)
const credit = ref<UserCredit | null>(null)

async function load() {
  loading.value = true
  try {
    const result = await pageUsersApi({ ...query })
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

function changePage(page: number) {
  query.page = page
  load()
}

async function changeStatus(row: UserVO, value: boolean | string | number) {
  const nextStatus = value ? 1 : 0
  try {
    await updateUserStatusApi(row.id, nextStatus)
    row.status = nextStatus
    ElMessage.success(nextStatus === 1 ? '账号已启用' : '账号已禁用')
  } catch {
    row.status = nextStatus === 1 ? 0 : 1
  }
}

async function openCredit(row: UserVO) {
  credit.value = null
  creditVisible.value = true
  credit.value = await getUserCreditApi(row.id)
}

async function resetPassword(row: UserVO) {
  const confirmed = await confirmAction(`确认将「${row.realName}」的密码重置为 123456 吗？`, '重置密码', {
    confirmButtonText: '重置',
  })
  if (!confirmed) {
    return
  }
  await resetUserPasswordApi(row.id)
  ElMessage.success('密码已重置为 123456')
}

onMounted(load)
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="ADMIN · USERS"
      title="用户管理"
      subtitle="查看校园用户，控制账号状态并重置密码。"
    >
      <el-tag type="success" effect="light" round>共 {{ total }} 位用户</el-tag>
    </PageHeader>

    <section class="filter-bar gl-card">
      <el-input
        v-model="query.keyword"
        placeholder="用户名 / 姓名 / 学号"
        clearable
        style="width: 240px"
        @keyup.enter="search"
      />
      <el-select v-model="query.role" placeholder="全部角色" style="width: 140px">
        <el-option label="全部角色" value="" />
        <el-option label="学生" value="STUDENT" />
        <el-option label="管理员" value="ADMIN" />
        <el-option label="交接员" value="HANDOVER" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" style="width: 140px">
        <el-option label="全部状态" value="" />
        <el-option label="正常" :value="1" />
        <el-option label="已禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="query.keyword = ''; query.role = ''; query.status = ''; search()">重置</el-button>
    </section>

    <el-table v-loading="loading" :data="list" row-key="id" class="table">
      <el-table-column label="用户" min-width="200">
        <template #default="{ row }">
          <div class="user-cell">
            <el-avatar :size="38" class="avatar">{{ row.realName?.slice(0, 1) }}</el-avatar>
            <div>
              <strong>{{ row.realName }}</strong>
              <span>@{{ row.username }}</span>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="studentNo" label="学号" width="130">
        <template #default="{ row }">{{ row.studentNo || '--' }}</template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="140">
        <template #default="{ row }">{{ row.phone || '--' }}</template>
      </el-table-column>
      <el-table-column label="角色" width="100">
        <template #default="{ row }">
          <el-tag :type="row.role === 'ADMIN' ? 'warning' : row.role === 'HANDOVER' ? 'primary' : 'success'" effect="light" round size="small">
            {{ row.roleDesc || roleText(row.role) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status === 1"
            inline-prompt
            active-text="正常"
            inactive-text="禁用"
            @change="(value: boolean | string | number) => changeStatus(row, value)"
          />
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button size="small" text @click="openCredit(row)">信用档案</el-button>
          <el-button size="small" text @click="resetPassword(row)">重置密码</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <EmptyState title="没有匹配的用户" description="换个关键词或角色再试试。" />
      </template>
    </el-table>

    <el-drawer v-model="creditVisible" title="用户信用档案" size="420px">
      <div v-if="credit" class="credit-drawer">
        <div class="credit-hero">
          <span>信用分</span>
          <strong :class="{ low: credit.creditScore < 80 }">{{ credit.creditScore }}</strong>
          <p>{{ credit.realName }} · @{{ credit.username }}</p>
        </div>
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="收到的评价">{{ credit.reviewCount }} 条</el-descriptions-item>
          <el-descriptions-item label="平均评分">{{ credit.averageRating }} 分</el-descriptions-item>
          <el-descriptions-item label="逾期次数">{{ credit.overdueCount }} 次</el-descriptions-item>
          <el-descriptions-item label="异常次数">{{ credit.abnormalCount }} 次</el-descriptions-item>
          <el-descriptions-item label="完成借用">{{ credit.completedBorrowCount }} 次</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-drawer>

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

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  background: var(--gl-surface-soft);
  color: var(--gl-primary-dark);
  font-weight: 700;
}

.user-cell div {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.user-cell strong {
  font-size: 13px;
}

.user-cell span {
  color: var(--gl-muted);
  font-size: 11px;
}

.pager {
  margin-top: 20px;
}

.credit-drawer {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.credit-hero {
  padding: 20px;
  border-radius: 16px;
  text-align: center;
  background: linear-gradient(180deg, #eaf8f2, #fff);
  border: 1px solid var(--gl-border);
}

.credit-hero span {
  color: var(--gl-muted);
  font-size: 12px;
}

.credit-hero strong {
  display: block;
  margin: 6px 0 4px;
  font-size: 40px;
  letter-spacing: -0.04em;
  color: var(--gl-primary-dark);
}

.credit-hero strong.low {
  color: #ef4444;
}

.credit-hero p {
  color: var(--gl-text-2);
  font-size: 12px;
}
</style>
