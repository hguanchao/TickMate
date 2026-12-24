<template>
  <el-button type="primary" size="small" :disabled="disabled" @click="emit('search')">
    <template #icon>
      <el-icon>
        <i-lucide-search/>
      </el-icon>
    </template>
    <span>搜索</span>
  </el-button>
  <el-button size="small" :disabled="disabled" @click="emit('reset')">
    <template #icon>
      <el-icon>
        <i-lucide-refresh-cw/>
      </el-icon>
    </template>
    <span>重置</span>
  </el-button>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ disabled?: boolean }>(), {
  disabled: false
})

const emit = defineEmits<{ search: []; reset: [] }>()
</script>
