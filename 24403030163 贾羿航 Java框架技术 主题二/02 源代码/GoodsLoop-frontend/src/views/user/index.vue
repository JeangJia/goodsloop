<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getUserPublicProfileApi } from '@/api/user'
import { pageItemsApi } from '@/api/item'
import type { UserPublicProfile } from '@/types/user'
import type { ItemVO } from '@/types/item'
import PageHeader from '@/components/PageHeader.vue'
import ItemCard from '@/components/ItemCard.vue'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()

const userId = computed(() => Number(route.params.id))
const profile = ref<UserPublicProfile | null>(null)
const loading = ref(false)
const items = ref<ItemVO[]>([])
const itemLoading = ref(false)
const page = ref(1)
const total = ref(0)
const PAGE_SIZE = 8

const displayName = computed(
  () => profile.value?.nickname || profile.value?.realName || '同学',
)

async function loadProfile() {
  loading.value = true
  try {
    profile.value = await getUserPublicProfileApi(userId.value)
  } finally {
    loading.value = false
  }
}

async function loadItems() {
  itemLoading.value = true
  try {
    const result = await pageItemsApi({
      page: page.value,
      pageSize: PAGE_SIZE,
      ownerId: userId.value,
    })
    items.value = result.records
    total.value = result.total
  } finally {
    itemLoading.value = false
  }
}

function changePage(p: number) {
  page.value = p
  loadItems()
}

onMounted(async () => {
  await Promise.all([loadProfile(), loadItems()])
})

watch(userId, () => {
  page.value = 1
  Promise.all([loadProfile(), loadItems()])
})
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="MEMBER PROFILE"
      :title="displayName"
      subtitle="查看 TA 的信用档案与正在共享的闲置物品。"
    />

    <el-skeleton v-if="loading" animated :rows="4" class="gl-card profile-skeleton" />

    <template v-else-if="profile">
      <section class="profile-card gl-card fade-up">
        <div class="profile-head">
          <el-avatar :size="72" class="avatar">{{ displayName.slice(0, 1) }}</el-avatar>
          <div class="profile-meta">
            <h2>{{ displayName }}</h2>
            <p v-if="profile.nickname && profile.realName" class="real-name">
              实名 · {{ profile.realName }}
            </p>
            <div class="tags">
              <el-tag type="success" effect="light" round>校园认证</el-tag>
              <el-tag effect="plain" round>已完成 {{ profile.completedBorrowCount }} 次借用</el-tag>
            </div>
          </div>
        </div>

        <div class="credit-row">
          <div class="credit-cell">
            <span>信用分</span>
            <strong>{{ profile.creditScore }}</strong>
          </div>
          <div class="credit-cell">
            <span>平均评分</span>
            <strong>{{ profile.averageRating ? Number(profile.averageRating).toFixed(1) : '暂无' }}</strong>
          </div>
          <div class="credit-cell">
            <span>收到评价</span>
            <strong>{{ profile.reviewCount }} 条</strong>
          </div>
        </div>
      </section>

      <section v-if="profile.recentReviews?.length" class="reviews gl-card fade-up">
        <div class="section-head">
          <strong>TA 最近收到的评价</strong>
          <span class="dim">来自已完成借用</span>
        </div>
        <article v-for="review in profile.recentReviews" :key="review.id" class="review-item">
          <div class="review-head">
            <el-avatar :size="32">{{ review.reviewerName?.slice(0, 1) }}</el-avatar>
            <div>
              <strong>{{ review.reviewerName }}</strong>
              <p>{{ review.itemTitle || '借用评价' }}</p>
            </div>
            <el-rate :model-value="review.rating" disabled size="small" />
          </div>
          <p class="review-content">{{ review.content || '对方未填写文字评价' }}</p>
        </article>
      </section>

      <section class="items">
        <div class="section-head">
          <strong>TA 正在共享的闲置</strong>
          <span class="dim">可借 & 借出中</span>
        </div>

        <el-skeleton v-if="itemLoading" animated :rows="4" />

        <template v-else>
          <div v-if="items.length" class="grid">
            <ItemCard v-for="item in items" :key="item.id" :item="item" />
          </div>
          <EmptyState
            v-else
            title="TA 暂时没有在共享的物品"
            description="可以先去物品广场逛逛，看看其他同学分享的闲置。"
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
        </template>
      </section>
    </template>
  </div>
</template>

<style scoped>
.profile-skeleton {
  padding: 22px;
}

.profile-card {
  padding: 24px 26px;
  margin-bottom: 16px;
}

.profile-head {
  display: flex;
  align-items: center;
  gap: 18px;
}

.avatar {
  background: var(--gl-gradient);
  color: #fff;
  font-size: 26px;
  font-weight: 700;
  flex-shrink: 0;
}

.profile-meta h2 {
  font-size: 20px;
  letter-spacing: -0.01em;
}

.profile-meta .real-name {
  margin-top: 2px;
  color: var(--gl-muted);
  font-size: 12px;
}

.tags {
  margin-top: 8px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.credit-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 20px;
}

.credit-cell {
  background: var(--gl-surface-soft);
  border-radius: 14px;
  padding: 14px 16px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.credit-cell span {
  color: var(--gl-text-2);
  font-size: 12px;
}

.credit-cell strong {
  font-size: 22px;
  letter-spacing: -0.02em;
  color: var(--gl-primary-dark);
}

.reviews {
  padding: 20px 22px;
  margin-bottom: 22px;
}

.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 14px;
}

.section-head strong {
  font-size: 16px;
}

.section-head .dim {
  color: var(--gl-muted);
  font-size: 12px;
}

.review-item {
  padding: 12px 0;
  border-bottom: 1px solid #f2f6f4;
}

.review-item:last-child {
  border-bottom: none;
}

.review-head {
  display: flex;
  align-items: center;
  gap: 10px;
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
  margin-top: 8px;
  color: var(--gl-text-2);
  font-size: 13px;
  line-height: 1.7;
}

.items .section-head {
  margin-bottom: 14px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 16px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 18px;
}

@media (max-width: 560px) {
  .credit-row {
    grid-template-columns: 1fr;
  }
}
</style>
