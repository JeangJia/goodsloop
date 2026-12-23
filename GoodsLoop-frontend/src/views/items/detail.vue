<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Edit, RefreshRight, ShoppingCart, Star, StarFilled } from '@element-plus/icons-vue'
import { confirmAction } from '@/utils/dialog'
import { addFavoriteApi, removeFavoriteApi } from '@/api/favorite'
import { deleteItemApi, itemDetailApi, offShelfItemApi } from '@/api/item'
import { addItemCommentApi, pageItemCommentsApi } from '@/api/comment'
import { reserveApi } from '@/api/borrow'
import { useUserStore } from '@/stores/user'
import type { ItemDetailVO } from '@/types/item'
import type { ItemComment } from '@/types/comment'
import { conditionText, formatCurrency, formatDateTime, itemStatusMeta } from '@/utils/format'
import ItemFormDialog from '@/components/ItemFormDialog.vue'
import EmptyState from '@/components/EmptyState.vue'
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
const startTime = ref('')
const endTime = ref('')
const remark = ref('')

const COMMENT_PAGE_SIZE = 5
const COMMENTS_MAX_LENGTH = 500
const comments = ref<ItemComment[]>([])
const commentTotal = ref(0)
const commentPage = ref(1)
const commentText = ref('')
const commentLoading = ref(false)
const commentSubmitting = ref(false)
const replyTarget = ref<{ commentId: number; userName: string } | null>(null)

const isOwner = computed(() => detail.value?.ownerId === userStore.profile?.id)
const commentPlaceholder = computed(() =>
  replyTarget.value
    ? `回复 @${replyTarget.value.userName}：`
    : '关于这件物品，你想问点什么或说点什么？',
)
const replyTotal = computed(() =>
  comments.value.reduce((sum, comment) => sum + (comment.replies?.length || 0), 0),
)
const statusMeta = computed(() => itemStatusMeta(detail.value?.status))
const canReserve = computed(
  () => (detail.value?.status === 1 || detail.value?.status === 2) && !isOwner.value,
)
const showImage = computed(() => Boolean(detail.value?.coverImage) && !imageError.value)
const quickRanges = [3, 7, 14]

function pad(value: number) {
  return String(value).padStart(2, '0')
}

function toPickerValue(date: Date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function nextAvailableStart() {
  const date = new Date()
  date.setSeconds(0, 0)
  const minutes = date.getMinutes()
  date.setMinutes(minutes < 30 ? 30 : 60)
  return date
}

function applyDays(days: number) {
  const start = nextAvailableStart()
  const end = new Date(start)
  end.setDate(end.getDate() + days)
  startTime.value = toPickerValue(start)
  endTime.value = toPickerValue(end)
}

function disabledDate(date: Date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return date.getTime() < today.getTime()
}

async function load() {
  loading.value = true
  imageError.value = false
  try {
    detail.value = await itemDetailApi(itemId.value)
    await loadComments(1)
  } catch {
    detail.value = null
    comments.value = []
    commentTotal.value = 0
  } finally {
    loading.value = false
  }
}

async function loadComments(page = commentPage.value) {
  commentLoading.value = true
  try {
    const data = await pageItemCommentsApi(itemId.value, { page, pageSize: COMMENT_PAGE_SIZE })
    comments.value = data.records
    commentTotal.value = data.total
    commentPage.value = page
  } catch {
    comments.value = []
    commentTotal.value = 0
  } finally {
    commentLoading.value = false
  }
}

function changeCommentPage(page: number) {
  loadComments(page)
}

function startReply(comment: ItemComment) {
  replyTarget.value = { commentId: comment.id, userName: comment.userName }
  commentText.value = ''
}

function cancelReply() {
  replyTarget.value = null
}

async function submitComment() {
  const content = commentText.value.trim()
  if (!content) {
    ElMessage.warning(replyTarget.value ? '请输入回复内容' : '请输入评论内容')
    return
  }
  if (content.length > COMMENTS_MAX_LENGTH) {
    ElMessage.warning(`评论内容不能超过 ${COMMENTS_MAX_LENGTH} 个字符`)
    return
  }
  const parentId = replyTarget.value?.commentId
  commentSubmitting.value = true
  try {
    await addItemCommentApi(itemId.value, content, parentId)
    ElMessage.success(parentId ? '回复已发布' : '评论已发布')
    commentText.value = ''
    replyTarget.value = null
    await loadComments(parentId ? commentPage.value : 1)
  } finally {
    commentSubmitting.value = false
  }
}

function openReserve() {
  applyDays(3)
  remark.value = ''
  reserveVisible.value = true
}

function goOwner() {
  if (detail.value?.ownerId) {
    router.push(`/user/${detail.value.ownerId}`)
  }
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
  if (!startTime.value || !endTime.value) {
    ElMessage.warning('请选择预约时段')
    return
  }
  const start = new Date(startTime.value.replace(' ', 'T'))
  const end = new Date(endTime.value.replace(' ', 'T'))
  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime())) {
    ElMessage.warning('预约时间格式不正确')
    return
  }
  if (start.getTime() < Date.now() - 30_000) {
    ElMessage.warning('开始时间不能早于当前时间')
    return
  }
  if (end.getTime() <= start.getTime()) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  submitting.value = true
  try {
    await reserveApi({
      itemId: itemId.value,
      startTime: startTime.value,
      endTime: endTime.value,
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
        <div class="left-col">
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

          <section class="comments gl-card">
            <div class="comments-head">
              <strong><el-icon><ChatDotRound /></el-icon>物品评论</strong>
              <span class="dim">
                {{
                  replyTotal
                    ? `共 ${commentTotal} 条评论 · ${replyTotal} 条回复`
                    : `共 ${commentTotal} 条评论 · 聊聊这件物品`
                }}
              </span>
            </div>

            <div class="comment-editor">
              <el-avatar :size="34" class="comment-avatar">{{ userStore.displayName.slice(0, 1) }}</el-avatar>
              <div class="comment-editor-main">
                <div v-if="replyTarget" class="reply-banner">
                  <span>正在回复 <strong>@{{ replyTarget.userName }}</strong></span>
                  <button type="button" class="reply-cancel" @click="cancelReply">取消回复</button>
                </div>
                <el-input
                  v-model="commentText"
                  type="textarea"
                  :rows="3"
                  :maxlength="COMMENTS_MAX_LENGTH"
                  show-word-limit
                  resize="none"
                  :placeholder="commentPlaceholder"
                  @keydown.ctrl.enter="submitComment"
                />
                <div class="comment-editor-foot">
                  <span class="dim">
                    {{
                      replyTarget
                        ? `回复将展示在 @${replyTarget.userName} 的评论下方`
                        : `以 ${userStore.displayName} 的身份发布，所有同学可见`
                    }}
                  </span>
                  <el-button
                    type="primary"
                    :loading="commentSubmitting"
                    :disabled="!commentText.trim()"
                    @click="submitComment"
                  >
                    {{ replyTarget ? '发布回复' : '发布评论' }}
                  </el-button>
                </div>
              </div>
            </div>

            <div v-loading="commentLoading" class="comment-list">
              <article v-for="comment in comments" :key="comment.id" class="comment-item">
                <div class="comment-main">
                  <el-avatar :size="34" class="comment-avatar">{{ comment.userName?.slice(0, 1) }}</el-avatar>
                  <div class="comment-body">
                    <div class="comment-meta">
                      <strong>
                        {{ comment.userName }}
                        <em v-if="comment.userId === detail.ownerId" class="owner-badge">物主</em>
                      </strong>
                      <span class="dim">{{ formatDateTime(comment.createTime) }}</span>
                    </div>
                    <p class="comment-text">{{ comment.content }}</p>
                    <div class="comment-actions">
                      <button type="button" class="comment-reply-btn" @click="startReply(comment)">
                        <el-icon><ChatLineRound /></el-icon>
                        回复{{ comment.replies?.length ? ` ${comment.replies.length}` : '' }}
                      </button>
                    </div>
                  </div>
                </div>

                <div v-if="comment.replies?.length" class="reply-list">
                  <article v-for="reply in comment.replies" :key="reply.id" class="reply-item">
                    <el-avatar :size="28" class="comment-avatar">{{ reply.userName?.slice(0, 1) }}</el-avatar>
                    <div class="comment-body">
                      <div class="comment-meta">
                        <strong>
                          {{ reply.userName }}
                          <em v-if="reply.userId === detail.ownerId" class="owner-badge">物主</em>
                          <span
                            v-if="reply.replyToUserName && reply.replyToUserName !== comment.userName"
                            class="reply-to"
                          >
                            回复 @{{ reply.replyToUserName }}
                          </span>
                        </strong>
                        <span class="dim">{{ formatDateTime(reply.createTime) }}</span>
                      </div>
                      <p class="comment-text">{{ reply.content }}</p>
                      <div class="comment-actions">
                        <button type="button" class="comment-reply-btn" @click="startReply(reply)">
                          <el-icon><ChatLineRound /></el-icon>
                          回复
                        </button>
                      </div>
                    </div>
                  </article>
                </div>
              </article>

              <EmptyState
                v-if="!commentLoading && !comments.length"
                title="还没有评论"
                description="来发布第一条评论，帮其他同学了解这件物品吧。"
              />

              <div v-if="commentTotal > COMMENT_PAGE_SIZE" class="comment-pager">
                <el-pagination
                  background
                  layout="prev, pager, next"
                  :total="commentTotal"
                  :page-size="COMMENT_PAGE_SIZE"
                  :current-page="commentPage"
                  @current-change="changeCommentPage"
                />
              </div>
            </div>
          </section>
        </div>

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

          <div v-if="detail.pickupLocation" class="note location">
            <el-icon><InfoFilled /></el-icon>
            <div>
              <strong>默认取还地点</strong>
              <p>{{ detail.pickupLocation }}</p>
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

          <div class="owner clickable" @click="goOwner">
            <el-avatar :size="44" class="owner-avatar">{{ detail.ownerName?.slice(0, 1) }}</el-avatar>
            <div class="owner-meta">
              <strong>{{ detail.ownerName }}</strong>
              <span>发布人 · {{ detail.ownerPhone || '未公开联系方式' }}</span>
              <span class="owner-credit">
                信用分 {{ detail.ownerCreditScore ?? 100 }}
                · {{ detail.ownerAverageRating || '暂无' }} 分
                · {{ detail.ownerReviewCount || 0 }} 条评价
              </span>
            </div>
            <el-tag type="success" effect="light" round>校园认证</el-tag>
            <el-icon class="owner-arrow"><ArrowRight /></el-icon>
          </div>

          <div v-if="detail.ownerRecentReviews?.length" class="owner-reviews">
            <div class="slots-head">
              <strong>物主最近评价</strong>
              <span class="dim">来自已完成借用</span>
            </div>
            <article v-for="review in detail.ownerRecentReviews" :key="review.id" class="owner-review">
              <div class="owner-review-head">
                <strong>{{ review.reviewerName }}</strong>
                <el-rate :model-value="review.rating" disabled size="small" />
              </div>
              <p>{{ review.content || '未填写文字评价' }}</p>
            </article>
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
            <div class="time-range">
              <el-date-picker
                v-model="startTime"
                type="datetime"
                placeholder="开始时间"
                value-format="YYYY-MM-DD HH:mm"
                format="YYYY-MM-DD HH:mm"
                :disabled-date="disabledDate"
                popper-class="gl-datetime-popper"
                style="width: 100%"
              />
              <span class="time-separator">至</span>
              <el-date-picker
                v-model="endTime"
                type="datetime"
                placeholder="结束时间"
                value-format="YYYY-MM-DD HH:mm"
                format="YYYY-MM-DD HH:mm"
                :disabled-date="disabledDate"
                popper-class="gl-datetime-popper"
                style="width: 100%"
              />
            </div>
            <div class="quick-ranges">
              <span>快捷选择</span>
              <button
                v-for="days in quickRanges"
                :key="days"
                type="button"
                @click="applyDays(days)"
              >
                {{ days }} 天
              </button>
            </div>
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

.left-col {
  display: flex;
  flex-direction: column;
  gap: 24px;
  min-width: 0;
}

.comments {
  padding: 22px 24px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.comments-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}

.comments-head strong {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  letter-spacing: -0.01em;
}

.comments-head strong .el-icon {
  color: var(--gl-primary-dark);
}

.comments-head .dim {
  font-size: 11px;
}

.comment-editor {
  display: flex;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 16px;
  background: var(--gl-surface-soft);
  border: 1px solid var(--gl-border);
}

.comment-editor-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.comment-editor-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.comment-editor-foot .dim {
  font-size: 11px;
}

.comment-avatar {
  flex-shrink: 0;
  background: var(--gl-gradient);
  color: #fff;
  font-weight: 700;
  font-size: 13px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  min-height: 80px;
}

.comment-item {
  padding: 14px 0;
}

.comment-item + .comment-item {
  border-top: 1px dashed var(--gl-border);
}

.comment-main {
  display: flex;
  gap: 12px;
}

.comment-actions {
  margin-top: 6px;
}

.comment-reply-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 0;
  border: none;
  background: transparent;
  color: var(--gl-muted);
  font-size: 12px;
  cursor: pointer;
  transition: color 0.2s ease;
}

.comment-reply-btn:hover {
  color: var(--gl-primary-dark);
}

.reply-list {
  margin: 10px 0 0 46px;
  padding: 2px 0 2px 14px;
  border-left: 2px solid var(--gl-border);
  display: flex;
  flex-direction: column;
}

.reply-item {
  display: flex;
  gap: 10px;
  padding: 8px 0;
}

.reply-item + .reply-item {
  border-top: 1px dashed var(--gl-border);
}

.reply-to {
  font-size: 11px;
  font-weight: 500;
  color: var(--gl-muted);
}

.reply-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 6px 10px;
  border-radius: 10px;
  background: rgba(18, 185, 129, 0.08);
  color: var(--gl-text-2);
  font-size: 12px;
}

.reply-banner strong {
  color: var(--gl-primary-dark);
}

.reply-cancel {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--gl-primary-dark);
  font-size: 12px;
  cursor: pointer;
}

.comment-body {
  flex: 1;
  min-width: 0;
}

.comment-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.comment-meta strong {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}

.comment-meta .dim {
  font-size: 11px;
  flex-shrink: 0;
}

.owner-badge {
  font-style: normal;
  font-size: 10px;
  font-weight: 600;
  padding: 1px 7px;
  border-radius: 999px;
  color: var(--gl-primary-dark);
  background: rgba(18, 185, 129, 0.12);
  border: 1px solid rgba(18, 185, 129, 0.25);
}

.comment-text {
  margin-top: 6px;
  color: var(--gl-text-2);
  font-size: 13px;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
}

.comment-pager {
  display: flex;
  justify-content: center;
  padding-top: 12px;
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

.owner.clickable {
  cursor: pointer;
  transition: border-color 0.2s ease, background 0.2s ease;
}

.owner.clickable:hover {
  border-color: rgba(14, 159, 110, 0.4);
  background: var(--gl-surface-soft);
}

.owner-arrow {
  color: var(--gl-muted);
  font-size: 16px;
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

.owner-credit {
  color: var(--gl-primary-dark) !important;
  font-weight: 600;
}

.owner-reviews {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed var(--gl-border);
}

.owner-review {
  padding: 10px 0;
}

.owner-review + .owner-review {
  border-top: 1px dashed var(--gl-border);
}

.owner-review-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.owner-review-head strong {
  font-size: 12px;
}

.owner-review p {
  margin-top: 4px;
  color: var(--gl-text-2);
  font-size: 12px;
  line-height: 1.6;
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

.time-range {
  width: 100%;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 8px;
}

.time-separator {
  color: var(--gl-muted);
  font-size: 12px;
}

.quick-ranges {
  width: 100%;
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--gl-muted);
  font-size: 11px;
}

.quick-ranges button {
  border: 1px solid var(--gl-border);
  background: #fff;
  color: var(--gl-text-2);
  border-radius: 999px;
  padding: 3px 10px;
  font-size: 11px;
  cursor: pointer;
}

.quick-ranges button:hover {
  color: var(--gl-primary-dark);
  border-color: rgba(14, 159, 110, 0.4);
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
