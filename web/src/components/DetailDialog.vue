<template>
  <el-dialog v-model="visible" :title="title" :style="{width, minWidth}">
    <el-descriptions :column="column" border>
      <template v-for="item in items" :key="item.prop || item.label">
        <el-descriptions-item
            v-if="!item.show || item.show(data)"
            :label="item.label"
            :span="item.span"
            label-class-name="tk-descriptions-item"
        >
          <slot v-if="item.slot" :name="item.slot" :data="data" :item="item"/>
          <template v-else>{{ item.formatter ? item.formatter(data) : (item.prop ? data?.[item.prop] : '') }}</template>
        </el-descriptions-item>
      </template>
    </el-descriptions>
    <template #footer>
      <span class="dialog-footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="visible = false">确定</el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import type {DetailItem} from '@/model'

const visible = defineModel<boolean>({default: false})

withDefaults(defineProps<{
  title?: string
  data: Record<string, any>
  items: DetailItem[]
  width?: string | number
  minWidth?: string | number
  column?: number
}>(), {
  title: '详情',
  width: '30%',
  minWidth: '500px',
  column: 1
})
</script>
