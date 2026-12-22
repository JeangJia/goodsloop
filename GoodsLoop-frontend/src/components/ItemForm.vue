<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules, UploadRequestOptions } from 'element-plus'
import { createItemApi, updateItemApi, uploadImageApi } from '@/api/item'
import { listCategoriesApi } from '@/api/category'
import type { Category, ItemDetailVO, ItemForm as ItemFormData } from '@/types/item'

const props = defineProps<{
  item?: ItemDetailVO | null
}>()

const emit = defineEmits<{
  saved: []
  cancel: []
}>()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const uploading = ref(false)
const categories = ref<Category[]>([])

const emptyForm = (): ItemFormData => ({
  categoryId: null,
  title: '',
  description: '',
  coverImage: '',
  conditionLevel: 2,
  deposit: 0,
  itemValue: 0,
  borrowNote: '',
  pickupLocation: '',
})

const form = reactive<ItemFormData>(emptyForm())

const rules: FormRules<ItemFormData> = {
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  title: [{ required: true, message: '请填写物品名称', trigger: 'blur' }],
  conditionLevel: [{ required: true, message: '请选择成色', trigger: 'change' }],
}

async function initForm() {
  form.id = undefined
  Object.assign(form, emptyForm())
  if (props.item) {
    Object.assign(form, {
      id: props.item.id,
      categoryId: props.item.categoryId,
      title: props.item.title,
      description: props.item.description ?? '',
      coverImage: props.item.coverImage ?? '',
      conditionLevel: props.item.conditionLevel,
      deposit: Number(props.item.deposit ?? 0),
      itemValue: Number(props.item.itemValue ?? 0),
      borrowNote: props.item.borrowNote ?? '',
      pickupLocation: props.item.pickupLocation ?? '',
    })
  }
  try {
    categories.value = await listCategoriesApi()
  } catch {
    categories.value = []
  }
  formRef.value?.clearValidate()
}

onMounted(initForm)

watch(
  () => props.item,
  () => initForm(),
)

async function handleUpload(options: UploadRequestOptions) {
  uploading.value = true
  try {
    const result = await uploadImageApi(options.file)
    form.coverImage = result.url
    ElMessage.success('封面已上传')
  } finally {
    uploading.value = false
  }
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  if (!form.categoryId) {
    ElMessage.warning('请选择分类')
    return
  }
  submitting.value = true
  try {
    if (form.id) {
      await updateItemApi({ ...form })
      ElMessage.success('修改已提交，等待管理员重新审核')
    } else {
      await createItemApi({ ...form })
      ElMessage.success('发布成功，等待管理员审核')
    }
    emit('saved')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="item-form">
    <div class="form-layout">
      <div class="cover-column">
        <el-upload
          class="cover-upload"
          :show-file-list="false"
          :http-request="handleUpload"
          accept="image/jpeg,image/png,image/webp"
        >
          <div v-if="form.coverImage" class="cover-preview">
            <img :src="form.coverImage" alt="封面" />
            <span class="cover-mask">{{ uploading ? '上传中...' : '更换封面' }}</span>
          </div>
          <div v-else class="cover-empty">
            <el-icon :size="28"><Plus /></el-icon>
            <span>{{ uploading ? '上传中...' : '上传封面图' }}</span>
            <small>支持 jpg/png/webp，≤5MB</small>
          </div>
        </el-upload>
      </div>

      <div class="fields">
        <el-form-item label="物品名称" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="例如：索尼 A7M3 微单相机" />
        </el-form-item>

        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="选择分类" style="width: 100%">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>

        <div class="two-cols">
          <el-form-item label="成色" prop="conditionLevel">
            <el-select v-model="form.conditionLevel" style="width: 100%">
              <el-option label="全新" :value="1" />
              <el-option label="良好" :value="2" />
              <el-option label="一般" :value="3" />
              <el-option label="有使用痕迹" :value="4" />
            </el-select>
          </el-form-item>
          <el-form-item label="押金（元）">
            <el-input-number v-model="form.deposit" :min="0" :precision="2" :step="10" style="width: 100%" />
          </el-form-item>
        </div>

        <div class="two-cols">
          <el-form-item label="物品价值（元）">
            <el-input-number v-model="form.itemValue" :min="0" :precision="2" :step="10" style="width: 100%" />
          </el-form-item>
        </div>

        <el-form-item label="物品描述">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="1000"
            show-word-limit
            placeholder="描述物品的配件、状态与适用场景"
          />
        </el-form-item>

        <el-form-item label="默认取还地点">
          <el-input
            v-model="form.pickupLocation"
            maxlength="100"
            placeholder="例如：图书馆一楼大厅 / 3 号宿舍楼下"
          />
        </el-form-item>

        <el-form-item label="可借说明">
          <el-input
            v-model="form.borrowNote"
            type="textarea"
            :rows="2"
            maxlength="500"
            show-word-limit
            placeholder="例如：仅限校内借用，请勿转借"
          />
        </el-form-item>
      </div>
    </div>
  </el-form>

  <div class="form-actions">
    <el-button @click="emit('cancel')">取消</el-button>
    <el-button type="primary" :loading="submitting" @click="submit">
      {{ form.id ? '保存并重新提交审核' : '发布物品' }}
    </el-button>
  </div>
</template>

<style scoped>
.form-layout {
  display: grid;
  grid-template-columns: 240px 1fr;
  gap: 22px;
}

.cover-upload {
  width: 100%;
}

.cover-preview,
.cover-empty {
  position: relative;
  width: 100%;
  aspect-ratio: 4 / 3;
  border-radius: 16px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  cursor: pointer;
  border: 1px dashed rgba(16, 35, 28, 0.18);
  background: #f6faf8;
  color: var(--gl-text-2);
  transition: border-color 0.2s ease, background 0.2s ease;
}

.cover-empty:hover {
  border-color: var(--gl-primary);
  background: var(--gl-surface-soft);
}

.cover-empty small {
  color: var(--gl-muted);
  font-size: 11px;
}

.cover-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-mask {
  position: absolute;
  inset: auto 0 0 0;
  padding: 8px;
  text-align: center;
  font-size: 12px;
  color: #fff;
  background: rgba(16, 35, 28, 0.55);
}

.two-cols {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 6px;
}

@media (max-width: 700px) {
  .form-layout {
    grid-template-columns: 1fr;
  }
}
</style>
