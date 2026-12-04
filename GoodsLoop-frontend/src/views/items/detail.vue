<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Edit, RefreshRight, ShoppingCart, Star, StarFilled } from '@element-plus/icons-vue'
import { confirmAction } from '@/utils/dialog'
import { addFavoriteApi, removeFavoriteApi } from '@/api/favorite'
import { deleteItemApi, itemDetailApi, offShelfItemApi } from '@/api/item'
import { reserveApi } from '@/api/borrow'
import { useUserStore } from '@/stores/user'
import type { ItemDetailVO } from '@/types/item'
import { conditionText, formatCurrency, formatDateTime, itemStatusMeta } from '@/utils/format'
import ItemFormDialog from '@/components/ItemFormDialog.vue'
import StatusTag from '@/components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const itemId = computed(() => Number(route.params.id))
const detail = ref<ItemDetailVO | null>(null)
const loading = ref(false)
const imageError = ref(false)
const reserveVisible = ref(false)
const editVisible = ref(false)
const submitting = ref(false)
const favoriteLoading = ref(false)
const range = ref<string[]>([])
const remark = ref('')

const isOwner = computed(() => detail.value?.ownerId === userStore.profile?.id)
const statusMeta = computed(() => itemStatusMeta(detail.value?.status))
const canReserve = computed(
  () => (detail.value?.status === 1 || detail.value?.status === 2) && !isOwner.value,
)
const showImage = computed(() => Boolean(detail.value?.coverImage) && !imageError.value)
const shortcuts = [
  {
    text: '3 天',
    value: () => {
      const start = new Date()
      const end = new Date()
      end.setDate(end.getDate() + 3)
      return [start, end]
    },
  },
  {
    text: '7 天',
    value: () => {
      const start = new Date()
      const end = new Date()
      end.setDate(end.getDate() + 7)
      return [start, end]
    },
  },
  {
    text: '14 天',
    value: () => {
      const start = new Date()
      const end = new Date()
      end.setDate(end.getDate() + 14)
      return [start, end]
    },
  },
]

function disabledDate(date: Date) {
  return date.getTime() < Date.now() - 24 * 60 * 60 * 1000
}

async function load() {
  loading.value = true
  imageError.value = false
  try {
    detail.value = await itemDetailApi(itemId.value)
  } catch {
    detail.value = null
  } finally {
    loading.value = false
  }
}

function openReserve() {
  range.value = []
  remark.value = ''
  reserveVisible.value = true
}

async function toggleFavorite() {
  if (!detail.value) {
    return
  }
  favoriteLoading.value = true
  try {
    const next = !detail.value.favorited
    if (next) {
      await addFavoriteApi(itemId.value)
    } else {
      await removeFavoriteApi(itemId.value)
    }
    detail.value.favorited = next
    detail.value.favoriteCount = Math.max(0, (detail.value.favoriteCount || 0) + (next ? 1 : -1))
    ElMessage.success(next ? '已加入收藏' : '已取消收藏')
  } finally {
    favoriteLoading.value = false
  }
}

async function submitReserve() {
  const [startTime, endTime] = range.value ?? []
  if (!startTime || !endTime) {
    ElMessage.warning('请选择预约时段')
    return
  }
  submitting.value = true
  try {
    await reserveApi({
      itemId: itemId.value,
      startTime,
      endTime,
      remark: remark.value || undefined,
    })
    ElMessage.success('预约已提交，等待物主确认借出')
    reserveVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

async function handleOffShelf() {
  const confirmed = await confirmAction('下架后物品将不再出现在广场，确定继续吗？', '下架物品', {
    confirmButtonText: '下架',
  })
  if (!confirmed) {
    return
  }
  await offShelfItemApi(itemId.value)
  ElMessage.success('物品已下架')
  await load()
}

async function handleDelete() {
  const confirmed = await confirmAction(
    '删除后不可恢复（存在有效预约或借用时无法删除），确定删除吗？',
    '删除物品',
    { confirmButtonText: '删除' },
  )
  if (!confirmed) {
    return
  }
  await deleteItemApi(itemId.value)
  ElMessage.success('物品已删除')
  router.push('/items')
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<template>
  <div class="page-shell">
    <button class="back" type="button" @click="router.back()">
      <el-icon><ArrowLeft /></el-icon>
      返回
    </button>

    <el-skeleton v-if="loading" animated :rows="8" class="gl-card detail-skeleton" />

    <template v-else-if="detail">
      <div class="detail-grid">
        <section class="gallery gl-card">
          <div class="cover">
            <img
              v-if="showImage"
              :src="detail.coverImage"
              :alt="detail.title"
              @error="imageError = true"
            />
            <div v-else class="cover-empty">
              <el-icon :size="42"><Picture /></el-icon>
              <span>{{ detail.categoryName }}</span>
            </div>
            <span class="status-float" :class="`s-${detail.status}`">{{ statusMeta.text }}</span>
          </div>
          <div class="gallery-meta">
            <span><el-icon><Tickets /></el-icon>累计借出 {{ detail.borrowCount }} 次</span>
            <span><el-icon><Clock /></el-icon>发布于 {{ formatDateTime(detail.createTime) }}</span>
          </div>
        </section>

        <section class="info gl-card">
          <div class="info-top">
            <div class="tags">
              <el-tag type="info" effect="plain" round>{{ detail.categoryName }}</el-tag>
              <StatusTag kind="item" :value="detail.status" />
            </div>
            <h1>{{ detail.title }}</h1>
            <p class="desc">{{ detail.description || '物主还没有填写详细描述。' }}</p>
          </div>

          <div class="info-grid">
            <div>
              <span>成色</span>
              <strong>{{ conditionText(detail.conditionLevel) }}</strong>
            </div>
            <div>
              <span>押金</span>
              <strong>{{ formatCurrency(detail.deposit) }}</strong>
            </div>
            <div>
              <span>物品价值</span>
              <strong>{{ formatCurrency(detail.itemValue) }}</strong>
            </div>
            <div>
              <span>累计借用</span>
              <strong>{{ detail.borrowCount }} 次</strong>
            </div>
          </div>

          <div v-if="detail.borrowNote" class="note">
            <el-icon><InfoFilled /></el-icon>
            <div>
              <strong>可借说明</strong>
              <p>{{ detail.borrowNote }}</p>
            </div>
          </div>

          <el-alert
            v-if="detail.status === 4 && detail.auditRemark"
            :title="`审核未通过：${detail.auditRemark}`"
            type="error"
            :closable="false"
            show-icon
            class="audit-alert"
          />

          <div class="owner">
            <el-avatar :size="44" class="owner-avatar">{{ detail.ownerName?.slice(0, 1) }}</el-avatar>
            <div class="owner-meta">
              <strong>{{ detail.ownerName }}</strong>
              <span>发布人 · {{ detail.ownerPhone || '未公开联系方式' }}</span>
            </div>
            <el-tag type="success" effect="light" round>校园认证</el-tag>
          </div>

          <div class="slots">
            <div class="slots-head">
              <strong>已被预约的时段</strong>
              <span class="dim">预约时请避开以下区间</span>
            </div>
            <div v-if="detail.occupiedSlots?.length" class="slot-list">
              <span v-for="(slot, index) in detail.occupiedSlots" :key="index" class="slot">
                {{ formatDateTime(slot.startTime) }} → {{ formatDateTime(slot.endTime) }}
                <em>{{ slot.statusDesc }}</em>
              </span>
            </div>
            <p v-else class="dim empty-slots">暂无占用，欢迎预约。</p>
          </div>

          <div class="actions">
            <el-button
              v-if="detail.status === 1 || detail.status === 2 || detail.favorited"
              :type="detail.favorited ? 'warning' : 'default'"
              :icon="detail.favorited ? StarFilled : Star"
              :loading="favoriteLoading"
              plain
              @click="toggleFavorite"
            >
              {{ detail.favorited ? '已收藏' : '收藏' }} {{ detail.favoriteCount || 0 }}
            </el-button>

            <template v-if="isOwner">
              <el-button v-if="detail.status !== 2" :icon="Edit" @click="editVisible = true">编辑物品</el-button>
              <el-button v-if="detail.status !== 2 && detail.status !== 3" :icon="RefreshRight" @click="handleOffShelf">
                下架
              </el-button>
              <el-button type="danger" plain @click="handleDelete">删除</el-button>
            </template>
            <template v-else>
              <el-button type="primary" size="large" :icon="ShoppingCart" :disabled="!canReserve" @click="openReserve">
                {{ canReserve ? (detail.status === 2 ? '预约未来时段' : '预约借用') : '暂不可预约' }}
              </el-button>
              <span class="action-tip">
                {{
                  detail.status === 2
                    ? '物品当前借出中，可预约归还后的空闲时段。'
                    : '提交预约后由物主确认借出，逾期将自动记录异常。'
                }}
              </span>
            </template>
          </div>
        </section>
      </div>

      <el-dialog v-model="reserveVisible" title="预约借用" width="540px" align-center>
        <div class="reserve-head">
          <el-icon :size="18"><Calendar /></el-icon>
          <div>
            <strong>{{ detail.title }}</strong>
            <span>押金 {{ formatCurrency(detail.deposit) }} · 物主 {{ detail.ownerName }}</span>
          </div>
        </div>

        <el-form label-position="top">
          <el-form-item label="借用时段" required>
            <el-date-picker
              v-model="range"
              type="datetimerange"
              range-separator="至"
              start-placeholder="开始时间"
              end-placeholder="结束时间"
              value-format="YYYY-MM-DD HH:mm"
              format="YYYY-MM-DD HH:mm"
              :shortcuts="shortcuts"
              :disabled-date="disabledDate"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="remark" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="用途、联系人等（选填）" />
          </el-form-item>
        </el-form>

        <div v-if="detail.occupiedSlots?.length" class="conflict-hint">
          <el-icon><Warning /></el-icon>
          <div>
            <strong>该物品已有预约</strong>
            <p v-for="(slot, index) in detail.occupiedSlots" :key="index">
              {{ formatDateTime(slot.startTime) }} → {{ formatDateTime(slot.endTime) }}
            </p>
          </div>
        </div>

        <template #footer>
          <el-button @click="reserveVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="submitReserve">提交预约</el-button>
        </template>
      </el-dialog>

      <ItemFormDialog v-model="editVisible" :item="detail" @saved="load" />
    </template>

    <el-empty v-else description="物品不存在或已下架" />
  </div>
</template>

<style scoped>
.back {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: none;
  background: transparent;
  color: var(--gl-text-2);
  font-size: 13px;
  cursor: pointer;
  padding: 6px 0;
  margin-bottom: 16px;
}

.back:hover {
  color: var(--gl-primary-dark);
}

.detail-skeleton {
  padding: 24px;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1.08fr;
  gap: 24px;
  align-items: start;
}

.gallery {
  overflow: hidden;
}

.cover {
  position: relative;
  aspect-ratio: 4 / 3.1;
  background: linear-gradient(135deg, #e8f6ef, #d4efe3);
  display: grid;
  place-items: center;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: rgba(16, 35, 28, 0.4);
  letter-spacing: 0.1em;
  font-size: 13px;
}

.status-float {
  position: absolute;
  top: 16px;
  left: 16px;
  padding: 5px 14px;
  border-radius: 999px;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  background: rgba(16, 35, 28, 0.5);
  backdrop-filter: blur(8px);
}

.status-float.s-1 {
  background: rgba(14, 159, 110, 0.92);
}
.status-float.s-2 {
  background: rgba(245, 158, 11, 0.94);
}
.status-float.s-4 {
  background: rgba(239, 68, 68, 0.9);
}

.gallery-meta {
  display: flex;
  gap: 20px;
  padding: 14px 20px;
  color: var(--gl-text-2);
  font-size: 12px;
}

.gallery-meta span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.info {
  padding: 28px 30px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.tags {
  display: flex;
  gap: 8px;
  align-items: center;
}

.info h1 {
  margin-top: 12px;
  font-size: 28px;
  letter-spacing: -0.035em;
  line-height: 1.3;
}

.desc {
  margin-top: 10px;
  color: var(--gl-text-2);
  font-size: 14px;
  line-height: 1.85;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  padding: 16px;
  border-radius: 16px;
  background: #f6faf8;
}

.info-grid div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.info-grid span {
  color: var(--gl-muted);
  font-size: 11px;
}

.info-grid strong {
  font-size: 15px;
  letter-spacing: -0.01em;
}

.note {
  display: flex;
  gap: 10px;
  padding: 14px 16px;
  border-radius: 14px;
  background: #fff8ea;
  color: #92610a;
  font-size: 13px;
}

.note strong {
  display: block;
  margin-bottom: 2px;
}

.note p {
  color: #a16207;
  line-height: 1.7;
}

.audit-alert {
  border-radius: 12px;
}

.owner {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 16px;
  border: 1px solid var(--gl-border);
}

.owner-avatar {
  background: var(--gl-gradient);
  color: #fff;
  font-weight: 700;
}

.owner-meta {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.owner-meta span {
  color: var(--gl-muted);
  font-size: 11px;
}

.slots-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 8px;
}

.slots-head span {
  font-size: 11px;
}

.slot-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.slot {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 999px;
  background: #f2f7f5;
  font-size: 12px;
  color: var(--gl-text-2);
}

.slot em {
  font-style: normal;
  color: var(--gl-accent);
  font-size: 11px;
}

.empty-slots {
  font-size: 12px;
}

.actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding-top: 4px;
}

.action-tip {
  color: var(--gl-muted);
  font-size: 11px;
  flex: 1;
  min-width: 180px;
}

.reserve-head {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 14px 16px;
  border-radius: 14px;
  background: var(--gl-surface-soft);
  margin-bottom: 18px;
}

.reserve-head div {
  display: flex;
  flex-direction: column;
}

.reserve-head span {
  color: var(--gl-text-2);
  font-size: 12px;
}

.conflict-hint {
  display: flex;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #fff7ed;
  color: #b45309;
  font-size: 12px;
}

.conflict-hint p {
  margin-top: 2px;
}

@media (max-width: 960px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }

  .info {
    padding: 22px;
  }

  .info-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
