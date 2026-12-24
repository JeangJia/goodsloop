<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { getAdminLogPageApi } from '@/api/log'
import type { AdminLogQuery, AdminLogVO } from '@/types/log'
import { formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'

const loading = ref(false)
const list = ref<AdminLogVO[]>([])
const total = ref(0)

const query = reactive<AdminLogQuery>({
  page: 1,
  pageSize: 10,
  keyword: '',
  action: '',
})

const actions = [
  '审核通过',
  '审核驳回',
  '下架物品',
  '确认归还',
  '新增分类',
  '编辑分类',
  '删除分类',
  '启用用户',
  '禁用用户',
  '重置密码',
]

async function load() {
  loading.value = true
  try {
    const result = await getAdminLogPageApi({ ...query })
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

function reset() {
  query.keyword = ''
  query.action = ''
  search()
}

function changePage(page: number) {
  query.page = page
  load()
}

onMounted(load)
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="ADMIN · AUDIT LOG"
      title="操作日志"
      subtitle="追溯管理员的关键操作，保障平台运营可审计、可复盘。"
    >
      <el-tag type="info" effect="light" round>共 {{ total }} 条</el-tag>
    </PageHeader>

    <section class="filter-bar gl-card">
      <el-input
        v-model="query.keyword"
        placeholder="管理员名称 / 详情"
        clearable
        style="width: 240px"
        :prefix-icon="Search"
        @keyup.enter="search"
      />
      <el-select v-model="query.action" placeholder="全部操作" clearable style="width: 160px">
        <el-option v-for="action in actions" :key="action" :label="action" :value="action" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button :icon="Refresh" @click="reset">重置</el-button>
    </section>

    <el-table v-loading="loading" :data="list" row-key="id" class="table">
      <el-table-column prop="adminName" label="管理员" width="140" />
      <el-table-column label="操作" width="130">
        <template #default="{ row }">
          <el-tag effect="light" round size="small">{{ row.action }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="targetType" label="对象类型" width="110" />
      <el-table-column prop="targetId" label="对象ID" width="100">
        <template #default="{ row }">{{ row.targetId ?? '--' }}</template>
      </el-table-column>
      <el-table-column prop="detail" label="详情" min-width="220" show-overflow-tooltip />
      <el-table-column label="操作时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <template #empty>
        <EmptyState title="暂无操作日志" description="管理员执行审核、下架、归还等操作后会记录在这里。" />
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

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
