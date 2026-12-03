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
const formRef = ref<FormInstance>()

const form = reactive<CategoryForm>({
  name: '',
  icon: '',
  sort: 0,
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
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: Category) {
  form.id = row.id
  form.name = row.name
  form.icon = row.icon ?? ''
  form.sort = row.sort
  dialogVisible.value = true
  formRef.value?.clearValidate()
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
          <h3>{{ category.name }}</h3>
          <span>排序 {{ category.sort }} · {{ category.status === 1 ? '启用中' : '已停用' }}</span>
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
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  min-height: 120px;
}

.category-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.category-card:hover {
  transform: translateY(-3px);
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
  min-width: 0;
}

.category-main h3 {
  font-size: 15px;
  letter-spacing: -0.01em;
}

.category-main span {
  color: var(--gl-muted);
  font-size: 11px;
}

.category-actions {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

@media (max-width: 1000px) {
  .category-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .category-grid {
    grid-template-columns: 1fr;
  }
}
</style>
