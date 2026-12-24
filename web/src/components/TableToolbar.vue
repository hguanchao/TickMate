<template>
  <el-row>
    <el-button v-if="showCreate" plain type="primary" size="small" @click="emit('create')">
      <template #icon>
        <el-icon>
          <i-lucide-plus/>
        </el-icon>
      </template>
      <span>{{ createText }}</span>
    </el-button>
    <el-button v-if="showDelete" plain type="danger" size="small" :disabled="deleteDisabled" @click="emit('delete')">
      <template #icon>
        <el-icon>
          <i-lucide-trash/>
        </el-icon>
      </template>
      <span>{{ deleteText }}</span>
    </el-button>
    <slot/>
  </el-row>
</template>

<script setup lang="ts">
withDefaults(defineProps<{
  showCreate?: boolean
  showDelete?: boolean
  deleteDisabled?: boolean
  createText?: string
  deleteText?: string
}>(), {
  showCreate: true,
  showDelete: true,
  deleteDisabled: false,
  createText: '新增',
  deleteText: '删除'
})

const emit = defineEmits<{ create: []; delete: [] }>()
</script>
