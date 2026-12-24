<template>
  <div class="container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>TickMate</span>
        </div>
      </template>
      <el-form ref="loginFormRef" :model="loginForm" :rules="loginFormRules" @keyup.enter="login(loginFormRef)">
        <el-form-item prop="tenantId">
          <el-select
              v-model="loginForm.tenantId"
              size="large"
              placeholder="请选择租户系统"
              style="width: 100%"
          >
            <template #prefix>
              <el-icon>
                <i-lucide-building/>
              </el-icon>
            </template>
            <el-option v-for="item in tenantList" :key="item.id" :label="item.name" :value="item.code"/>
          </el-select>
        </el-form-item>
        <el-form-item prop="account">
          <el-input v-model="loginForm.account" size="large" placeholder="请输入账号">
            <template #prefix>
              <el-icon>
                <i-lucide-user/>
              </el-icon>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" type="password" show-password placeholder="请输入密码">
            <template #prefix>
              <el-icon>
                <i-lucide-lock/>
              </el-icon>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item prop="captchaCode">
          <el-input v-model="loginForm.captchaCode" placeholder="请输入验证码">
            <template #prefix>
              <el-icon>
                <i-lucide-key-round/>
              </el-icon>
            </template>
            <template #append>
              <el-image class="captcha-img" :src="captcha" @click="getCaptcha" style="text-align: center">
                <template #error>
                  <el-icon size="30" style="margin-top: 4px">
                    <i-lucide-image/>
                  </el-icon>
                </template>
              </el-image>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-button
              type="primary"
              size="large"
              :loading="loginLoading"
              style="width: 100%; margin-top: 15px"
              @click="login(loginFormRef)"
          >
            登录
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script lang="ts" setup>
import {Tenant} from '@/api/system'
import {get} from '@/utils/request'
import {authStore} from '@/store/system'
import type {FormInstance, FormRules} from 'element-plus'

const captcha = ref<string>('')
const getCaptcha = async () => {
  try {
    const response = await get<{ captcha: string }>('/captcha')
    captcha.value = response.data?.captcha || ''
  } catch {
    captcha.value = ''
  }
}

const loginForm = ref({
  tenantId: '000000',
  grantType: 'captcha',
  account: '',
  password: '',
  captchaCode: ''
})
const loginFormRef = ref<FormInstance>()
const loginLoading = ref(false)
const loginFormRules: FormRules = {
  account: [
    {required: true, message: '请输入账号', trigger: 'blur'}
  ],
  password: [
    {required: true, message: '请输入密码', trigger: 'blur'}
  ],
  captchaCode: [
    {required: true, message: '请输入验证码', trigger: 'blur'},
    {min: 4, max: 4, message: '长度应为4位数', trigger: 'blur'}
  ]
}

const login = (formEl: FormInstance | undefined) => {
  if (!formEl) return
  formEl.validate(async (valid) => {
    if (!valid) return
    loginLoading.value = true
    try {
      const success = await authStore().login(loginForm.value)
      if (!success) {
        loginForm.value.captchaCode = ''
        await getCaptcha()
      }
    } finally {
      loginLoading.value = false
    }
  })
}

const tenantList = ref<Tenant[]>([])
const init = async () => {
  try {
    tenantList.value = await Tenant.list()
  } catch {
    tenantList.value = []
  }
}

onMounted(() => {
  init()
  getCaptcha()
})
</script>

<style scoped>
.container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  background:
      radial-gradient(1200px 600px at 20% 0%, #e8f0ff 0%, transparent 60%),
      radial-gradient(1000px 500px at 100% 100%, #eef4ff 0%, transparent 55%),
      #f8fafc;
}

.el-card {
  width: 450px;
  max-width: calc(100% - 32px);
  padding: 0 15px;
  animation: tk-fade-up .45s var(--tk-ease-out) both;
}

.card-header {
  text-align: center;
  font-size: 30px;
}

.card-footer {
  padding-top: 15px;
  text-align: center;
}

.el-form-item {
  margin: 0 auto;
}

.el-input,
.el-select {
  height: 40px;
  margin: 10px 0;
}

:deep(.el-form-item__error) {
  top: 85%;
}

:deep(.el-input-group__append) {
  padding: 0;
  width: 130px;
  margin-left: 5px;
  background-color: transparent;
  box-shadow: none;
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background: var(--el-fill-color-light);
  color: var(--el-text-color-secondary);
  font-size: 30px;
  margin: 0;
  padding: 0;
}

.captcha-img {
  width: 100%;
  height: 40px;
}
</style>
