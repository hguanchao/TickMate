<template>
  <el-form ref="formRef" class="query-form" :model="model" :inline="true" label-position="right">
    <template v-for="item in schema" :key="item.prop">
      <el-form-item :label="item.label" :prop="item.prop">
        <slot :name="`field-${item.prop}`" :item="item" :model="model">
          <el-input
              v-if="item.type === 'input' || !item.type"
              v-model="model[item.prop]"
              :placeholder="item.placeholder || `请输入${item.label}`"
              :clearable="item.clearable"
          />
          <el-select
              v-else-if="item.type === 'select'"
              v-model="model[item.prop]"
              :placeholder="item.placeholder || `请选择${item.label}`"
              :clearable="item.clearable"
          >
            <el-option
                v-for="option in item.options || []"
                :key="String(option.value)"
                :label="option.label"
                :value="option.value"
            />
          </el-select>
        </slot>
      </el-form-item>
    </template>
    <el-form-item>
      <search-actions :disabled="disabled" @search="handleSearch" @reset="handleReset"/>
    </el-form-item>
  </el-form>
</template>

<script setup lang="ts">
import type {FormInstance} from 'element-plus'
import type {SearchFormItem} from '@/model'
import SearchActions from '@/components/SearchActions.vue'

withDefaults(defineProps<{
  model: Record<string, any>
  schema: SearchFormItem[]
  disabled?: boolean
}>(), {
  disabled: false
})

const emit = defineEmits<{
  search: [formEl: FormInstance | undefined]
  reset: [formEl: FormInstance | undefined]
}>()

const formRef = ref<FormInstance>()
const handleSearch = () => emit('search', formRef.value)
const handleReset = () => emit('reset', formRef.value)
</script>
