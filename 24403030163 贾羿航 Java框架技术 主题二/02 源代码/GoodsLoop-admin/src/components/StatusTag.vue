<script setup lang="ts">
import { computed } from 'vue'
import { borrowStatusMeta, itemStatusMeta } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    kind?: 'item' | 'borrow'
    value: number
    text?: string
  }>(),
  { kind: 'item' },
)

const meta = computed(() =>
  props.kind === 'item' ? itemStatusMeta(props.value) : borrowStatusMeta(props.value),
)
</script>

<template>
  <el-tag :type="meta.type" effect="light" round size="small">{{ text || meta.text }}</el-tag>
</template>
