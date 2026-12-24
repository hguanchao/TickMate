<template>
  <el-dialog
      v-model="visible"
      :title="title"
      :style="{width, minWidth}"
      @open="emit('open')"
      @close="handleClose"
  >
    <el-form
        ref="formRef"
        :model="model"
        :rules="rules"
        :label-width="labelWidth"
        :disabled="disabled"
        :status-icon="statusIcon"
    >
      <el-row :gutter="20">
        <template v-for="item in schema" :key="item.prop">
          <el-col v-if="!item.show || item.show(model)" :span="item.span ?? 24">
            <el-form-item :label="item.label" :prop="item.prop">
              <slot v-if="item.slot" :name="item.slot" :model="model" :item="item"/>
              <el-select
                  v-else-if="item.type === 'select'"
                  v-model="model[item.prop]"
                  :placeholder="item.placeholder || `请选择${item.label}`"
                  v-bind="item.componentProps"
              >
                <el-option
                    v-for="option in item.options || []"
                    :key="String(option.value)"
                    :label="option.label"
                    :value="option.value"
                />
              </el-select>
              <el-radio-group
                  v-else-if="item.type === 'radio'"
                  v-model="model[item.prop]"
                  v-bind="item.componentProps"
              >
                <el-radio
                    v-for="option in item.options || []"
                    :key="String(option.value)"
                    :value="option.value"
                >
                  {{ option.label }}
                </el-radio>
              </el-radio-group>
              <el-input-number
                  v-else-if="item.type === 'number'"
                  v-model="model[item.prop]"
                  v-bind="item.componentProps"
              />
              <el-date-picker
                  v-else-if="item.type === 'date'"
                  v-model="model[item.prop]"
                  type="date"
                  format="YYYY-MM-DD"
                  value-format="YYYY-MM-DD"
                  :placeholder="item.placeholder || `请选择${item.label}`"
                  style="width: 100%"
                  v-bind="item.componentProps"
              />
              <el-input
                  v-else-if="item.type === 'textarea'"
                  v-model="model[item.prop]"
                  type="textarea"
                  :placeholder="item.placeholder || `请输入${item.label}`"
                  v-bind="item.componentProps"
              />
              <el-input
                  v-else
                  v-model="model[item.prop]"
                  :placeholder="item.placeholder || `请输入${item.label}`"
                  v-bind="item.componentProps"
              />
            </el-form-item>
          </el-col>
        </template>
      </el-row>
    </el-form>
    <template #footer>
      <span class="dialog-footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import type {FormInstance, FormRules} from 'element-plus'
import type {FormField} from '@/model'

const visible = defineModel<boolean>({default: false})

withDefaults(defineProps<{
  title?: string
  model: Record<string, any>
  schema: FormField[]
  rules?: FormRules
  width?: string | number
  minWidth?: string | number
  labelWidth?: string | number
  disabled?: boolean
  statusIcon?: boolean
}>(), {
  width: '30%',
  minWidth: '500px',
  labelWidth: '85px',
  disabled: false,
  statusIcon: false
})

const emit = defineEmits<{
  submit: []
  open: []
  close: []
}>()

const formRef = ref<FormInstance>()

const handleSubmit = () => {
  if (!formRef.value) return
  formRef.value.validate((valid) => {
    if (valid) emit('submit')
  })
}

const handleClose = () => {
  formRef.value?.clearValidate()
  emit('close')
}
</script>
