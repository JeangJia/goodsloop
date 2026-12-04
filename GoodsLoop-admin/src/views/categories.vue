<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  createCategoryApi,
  deleteCategoryApi,
  listAllCategoriesApi,
  updateCategoryApi,
} from '@/api/category'
import type { Category, CategoryForm } from '@/types/item'
import { confirmAction } from '@/utils/dialog'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'

const loading = ref(false)
const list = ref<Category[]>([])
const dialogVisible = ref(false)
const submitting = ref(false)
const statusUpdatingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const form = reactive<CategoryForm>({
  name: '',
  icon: '',
  sort: 0,
  status: 1,
})

const rules: FormRules<CategoryForm> = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }],
}

async function load() {
  loading.value = true
  try {
    list.value = await listAllCategoriesApi()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.id = undefined
  form.name = ''
  form.icon = ''
  form.sort = list.value.length + 1
  form.status = 1
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: Category) {
  form.id = row.id
  form.name = row.name
  form.icon = row.icon ?? ''
  form.sort = row.sort
  form.status = row.status
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function toggleStatus(row: Category, enabled: boolean) {
  const nextStatus = enabled ? 1 : 0
  if (row.status === nextStatus) {
    return
  }
  statusUpdatingId.value = row.id
  try {
    await updateCategoryApi({
      id: row.id,
      name: row.name,
      icon: row.icon ?? '',
      sort: row.sort,
      status: nextStatus,
    })
    row.status = nextStatus
    ElMessage.success(nextStatus === 1 ? '分类已启用' : '分类已停用')
  } finally {
    statusUpdatingId.value = null
  }
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    if (form.id) {
      await updateCategoryApi({ ...form })
      ElMessage.success('分类已更新')
    } else {
      await createCategoryApi({ ...form })
      ElMessage.success('分类已新增')
    }
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

async function remove(row: Category) {
  const confirmed = await confirmAction(
    `确认删除分类「${row.name}」吗？分类下存在物品时无法删除。`,
    '删除分类',
    { confirmButtonText: '删除' },
  )
  if (!confirmed) {
    return
  }
  await deleteCategoryApi(row.id)
  ElMessage.success('分类已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <div class="page-shell">
    <PageHeader
      eyebrow="ADMIN · CATEGORY"
      title="分类管理"
      subtitle="维护物品分类，帮助学生更快找到需要的闲置。"
    >
      <el-button type="primary" :icon="Plus" @click="openCreate">新增分类</el-button>
    </PageHeader>

    <div class="category-grid" v-loading="loading">
      <article v-for="category in list" :key="category.id" class="category-card gl-card">
        <div class="category-icon">
          <el-icon :size="20"><component :is="category.icon || 'Grid'" /></el-icon>
        </div>
        <div class="category-main">
          <div class="category-title">
            <h3>{{ category.name }}</h3>
            <el-tag
              :type="category.status === 1 ? 'success' : 'info'"
              effect="light"
              round
              size="small"
            >
              {{ category.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </div>
          <span>排序号 {{ category.sort }}</span>
        </div>
        <div class="category-status">
          <el-switch
            :model-value="category.status === 1"
            :loading="statusUpdatingId === category.id"
            inline-prompt
            active-text="启用"
            inactive-text="停用"
            @change="toggleStatus(category, Boolean($event))"
          />
        </div>
        <div class="category-actions">
          <el-button size="small" text @click="openEdit(category)">编辑</el-button>
          <el-button size="small" text type="danger" @click="remove(category)">删除</el-button>
        </div>
      </article>
      <EmptyState
        v-if="!loading && !list.length"
        title="还没有分类"
        description="新增分类后，学生发布物品时即可选择。"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑分类' : '新增分类'" width="460px" align-center>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" maxlength="50" placeholder="例如：数码设备" />
        </el-form-item>
        <el-form-item label="图标标识">
          <el-input v-model="form.icon" maxlength="50" placeholder="Element Plus 图标名，如 Camera" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="form.sort" :min="0" :max="999" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.category-grid {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 120px;
}

.category-card {
  width: 100%;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  padding: 15px 18px;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.category-card:hover {
  transform: translateX(3px);
  box-shadow: var(--gl-shadow-md);
}

.category-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  color: var(--gl-primary-dark);
  background: var(--gl-surface-soft);
  flex-shrink: 0;
}

.category-main {
  flex: 1;
  min-width: 180px;
}

.category-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.category-main h3 {
  font-size: 15px;
  letter-spacing: -0.01em;
}

.category-main span {
  color: var(--gl-muted);
  font-size: 11px;
}

.category-status {
  flex-shrink: 0;
}

.category-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}


</style>
