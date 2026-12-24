<script setup lang="ts">
import { computed } from 'vue'
import ItemForm from './ItemForm.vue'
import type { ItemDetailVO } from '@/types/item'

const props = defineProps<{
  modelValue: boolean
  item?: ItemDetailVO | null
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  saved: []
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value),
})

function onSaved() {
  visible.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="props.item ? '编辑物品' : '发布闲置物品'"
    width="720px"
    align-center
    destroy-on-close
  >
    <ItemForm :item="props.item" @saved="onSaved" @cancel="visible = false" />
  </el-dialog>
</template>
