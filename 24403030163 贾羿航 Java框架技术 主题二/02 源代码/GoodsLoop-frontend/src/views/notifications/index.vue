<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell, Check } from '@element-plus/icons-vue'
import {
  markAllNotificationsReadApi,
  markNotificationReadApi,
  pageNotificationsApi,
} from '@/api/notification'
import { useNotificationStore } from '@/stores/notification'
import type { NotificationItem } from '@/types/notification'
import { formatDateTime } from '@/utils/format'
import type { TagType } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'

type FilterKey = 'all' | 'unread'

const PAGE_SIZE = 10

const router = useRouter()
const notificationStore = useNotificationStore()

const filter = ref<FilterKey>('all')
const loading = ref(false)
const list = ref<NotificationItem[]>([])
const total = ref(0)
const page = ref(1)

async function load() {
  loading.value = true
  try {
    const result = await pageNotificationsApi({
      page: page.value,
      pageSize: PAGE_SIZE,
      readStatus: filter.value === 'unread' ? 0 : undefined,
    })
    list.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

function switchFilter(next: FilterKey) {
  filter.value = next
  page.value = 1
  load()
}

function changePage(next: number) {
  page.value = next
  load()
}

async function open(item: NotificationItem) {
  if (item.readStatus === 0) {
    await markNotificationReadApi(item.id)
    item.readStatus = 1
    notificationStore.fetchUnread()
  }
  if (item.relatedType === 'ITEM' && item.relatedId) {
    router.push(`/items/${item.relatedId}`)
    return
  }
  if (item.relatedType === 'BORROW' || item.relatedType === 'ABNORMAL') {
    router.push('/mine')
  }
}

async function readAll() {
  await markAllNotificationsReadApi()
  ElMessage.success('全部消息已标记为已读')
  notificationStore.fetchUnread()
  await load()
}

function typeTag(type: string): TagType {
  if (type === 'OVERDUE' || type === 'ABNORMAL_REPORTED') {
    return 'danger'
  }
  if (type === 'RESERVATION_CREATED' || type === 'RESERVATION_REJECTED') {
    return 'warning'
  }
  if (type === 'BORROW_RETURNED' || type === 'ITEM_AUDIT') {
    return 'success'
  }
  return 'info'
}

onMounted(load)
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="INBOX"
      title="消息通知"
      subtitle="审核结果、预约进度、借还提醒和异常处理都会在这里留痕。"
    >
      <el-button :icon="Check" :disabled="notificationStore.unreadCount === 0" @click="readAll">
        全部已读
      </el-button>
    </PageHeader>

    <div class="filter-row">
      <div class="filter-tabs">
        <button type="button" :class="{ active: filter === 'all' }" @click="switchFilter('all')">
          全部消息
        </button>
        <button type="button" :class="{ active: filter === 'unread' }" @click="switchFilter('unread')">
          未读消息
        </button>
      </div>
      <span class="unread-hint">
        <el-icon><Bell /></el-icon>
        {{ notificationStore.unreadCount }} 条未读
      </span>
    </div>

    <el-skeleton v-if="loading" animated :rows="6" class="gl-card loading-card" />

    <div v-else-if="list.length" class="message-list">
      <article
        v-for="item in list"
        :key="item.id"
        class="message gl-card fade-up"
        :class="{ unread: item.readStatus === 0 }"
        @click="open(item)"
      >
        <div class="message-icon">
          <el-icon :size="20"><Bell /></el-icon>
        </div>
        <div class="message-main">
          <div class="message-top">
            <strong>{{ item.title }}</strong>
            <el-tag :type="typeTag(item.type)" effect="light" round size="small">
              {{ item.typeDesc }}
            </el-tag>
          </div>
          <p>{{ item.content }}</p>
          <span class="message-time">{{ formatDateTime(item.createTime) }}</span>
        </div>
        <span v-if="item.readStatus === 0" class="unread-dot"></span>
      </article>
    </div>

    <EmptyState
      v-else
      title="没有消息"
      description="新的审核结果、预约和借还动态会第一时间出现在这里。"
    />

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
.filter-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.filter-tabs {
  display: flex;
  gap: 5px;
  padding: 5px;
  border-radius: 999px;
  background: #edf4f1;
}

.filter-tabs button {
  border: none;
  background: transparent;
  padding: 8px 18px;
  border-radius: 999px;
  color: var(--gl-text-2);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.filter-tabs button.active {
  background: #fff;
  color: var(--gl-primary-dark);
  box-shadow: 0 6px 14px rgba(16, 35, 28, 0.08);
}

.unread-hint {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--gl-muted);
  font-size: 12px;
}

.loading-card {
  padding: 22px;
}

.message-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.message {
  position: relative;
  display: flex;
  gap: 14px;
  padding: 18px 20px;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.message:hover {
  transform: translateY(-2px);
  box-shadow: var(--gl-shadow-md);
}

.message.unread {
  border-left: 3px solid var(--gl-primary);
}

.message-icon {
  width: 40px;
  height: 40px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  background: var(--gl-surface-soft);
  color: var(--gl-primary-dark);
  flex-shrink: 0;
}

.message-main {
  flex: 1;
  min-width: 0;
}

.message-top {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.message-top strong {
  font-size: 14px;
}

.message-main p {
  margin-top: 6px;
  color: var(--gl-text-2);
  font-size: 13px;
  line-height: 1.7;
}

.message-time {
  display: inline-block;
  margin-top: 8px;
  color: var(--gl-muted);
  font-size: 11px;
}

.unread-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--gl-accent);
  flex-shrink: 0;
  margin-top: 8px;
}

.pager {
  margin-top: 26px;
}

@media (max-width: 640px) {
  .filter-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .message {
    padding: 15px;
  }
}
</style>
