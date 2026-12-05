<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules, UploadRequestOptions } from 'element-plus'
import { reportAbnormalApi } from '@/api/abnormal'
import { uploadImageApi } from '@/api/item'
import type { AbnormalForm } from '@/types/borrow'

const props = defineProps<{
  modelValue: boolean
  borrowId: number
  itemTitle?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  success: []
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value),
})

const formRef = ref<FormInstance>()
const submitting = ref(false)
const uploading = ref(false)
const images = ref<string[]>([])
const form = reactive<AbnormalForm>({
  borrowId: 0,
  type: 1,
  description: '',
  images: '',
})

const rules: FormRules<AbnormalForm> = {
  type: [{ required: true, message: '请选择异常类型', trigger: 'change' }],
  description: [{ required: true, message: '请描述异常情况', trigger: 'blur' }],
}

watch(
  () => props.modelValue,
  (open) => {
    if (open) {
      form.borrowId = props.borrowId
      form.type = 1
      form.description = ''
      form.images = ''
      images.value = []
      formRef.value?.clearValidate()
    }
  },
)

async function handleImageUpload(options: UploadRequestOptions) {
  if (images.value.length >= 3) {
    ElMessage.warning('最多上传 3 张异常图片')
    return
  }
  uploading.value = true
  try {
    const result = await uploadImageApi(options.file)
    images.value.push(result.url)
    form.images = images.value.join(',')
    options.onSuccess?.(result)
    ElMessage.success('图片已上传')
  } finally {
    uploading.value = false
  }
}

function removeImage(index: number) {
  images.value.splice(index, 1)
  form.images = images.value.join(',')
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await reportAbnormalApi({ ...form })
    ElMessage.success('异常已登记，管理员会尽快处理')
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="登记异常" width="520px" align-center destroy-on-close>
    <div class="hint">
      <el-icon><WarningFilled /></el-icon>
      <span>物品：{{ itemTitle || '当前借用记录' }}</span>
    </div>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="异常类型" prop="type">
        <el-select v-model="form.type" style="width: 100%">
          <el-option label="物品损坏" :value="1" />
          <el-option label="物品丢失" :value="2" />
          <el-option label="借用逾期" :value="3" />
          <el-option label="其他情况" :value="4" />
        </el-select>
      </el-form-item>
      <el-form-item label="异常描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="4"
          maxlength="1000"
          show-word-limit
          placeholder="请描述异常发生的时间、部位与沟通情况"
        />
      </el-form-item>
      <el-form-item label="异常图片（选填，最多 3 张）">
        <div class="evidence-grid">
          <div v-for="(url, index) in images" :key="url" class="evidence-item">
            <el-image
              :src="url"
              :preview-src-list="images"
              :initial-index="index"
              fit="cover"
              class="evidence-image"
            />
            <button type="button" class="evidence-remove" @click="removeImage(index)">
              <el-icon><Close /></el-icon>
            </button>
          </div>
          <el-upload
            v-if="images.length < 3"
            class="evidence-upload"
            action="#"
            :show-file-list="false"
            :http-request="handleImageUpload"
            :disabled="uploading"
            accept="image/jpeg,image/png,image/webp"
          >
            <div class="upload-tile">
              <el-icon :size="18"><Plus /></el-icon>
              <span>{{ uploading ? '上传中...' : '添加图片' }}</span>
            </div>
          </el-upload>
        </div>
        <span class="upload-hint">支持 jpg、png、webp，单张不超过 5MB</span>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" :disabled="uploading" @click="submit">
        提交登记
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.hint {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border-radius: 12px;
  background: #fff7e8;
  color: #a16207;
  font-size: 13px;
  margin-bottom: 16px;
}

.evidence-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.evidence-item {
  position: relative;
  width: 86px;
  height: 86px;
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid var(--gl-border);
}

.evidence-image {
  width: 100%;
  height: 100%;
  display: block;
}

.evidence-remove {
  position: absolute;
  top: 3px;
  right: 3px;
  width: 20px;
  height: 20px;
  padding: 0;
  border: none;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  background: rgba(0, 0, 0, 0.55);
  cursor: pointer;
}

.evidence-upload :deep(.el-upload) {
  width: 86px;
  height: 86px;
}

.upload-tile {
  width: 86px;
  height: 86px;
  border: 1px dashed #b9d5c8;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: var(--gl-primary-dark);
  background: #f4faf7;
  font-size: 11px;
  cursor: pointer;
  transition: border-color 0.2s ease, background 0.2s ease;
}

.upload-tile:hover {
  border-color: var(--gl-primary);
  background: #ebf8f2;
}

.upload-hint {
  display: block;
  margin-top: 6px;
  color: var(--gl-muted);
  font-size: 11px;
}
</style>
