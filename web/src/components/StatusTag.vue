<template>
  <el-tag :type="isActive ? activeType : inactiveType">
    {{ isActive ? activeLabel : inactiveLabel }}
  </el-tag>
</template>

<script setup lang="ts">
import type {TagProps} from 'element-plus'

const props = withDefaults(defineProps<{
  value?: number | null
  activeValue?: number
  activeLabel?: string
  inactiveLabel?: string
  activeType?: TagProps['type']
  inactiveType?: TagProps['type']
}>(), {
  activeValue: 1,
  activeLabel: '正常',
  inactiveLabel: '禁用',
  activeType: 'success',
  inactiveType: 'danger'
})

const isActive = computed(() => props.value === props.activeValue)
</script>
