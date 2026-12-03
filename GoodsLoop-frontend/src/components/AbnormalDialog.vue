<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { reportAbnormalApi } from '@/api/abnormal'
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
const form = reactive<AbnormalForm>({
  borrowId: 0,
  type: 1,
  description: '',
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
      formRef.value?.clearValidate()
    }
  },
)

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
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交登记</el-button>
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
</style>
