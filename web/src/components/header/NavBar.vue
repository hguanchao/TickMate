<template>
  <div class="nav-bar">
    <el-space fill wrap>
      <div class="collapse-box" @click="toggle">
        <span v-if="collapse">
          <el-button link>
            <template #icon>
              <el-icon><i-lucide-panel-left-open/></el-icon>
            </template>
          </el-button>
        </span>
        <span v-else>
          <el-button link>
             <template #icon>
              <el-icon><i-lucide-panel-left-close/></el-icon>
            </template>
          </el-button>
        </span>
      </div>
    </el-space>
    <div class="nav-toolbar">
      <el-dropdown trigger="click" style="margin-right: 5px">
        <el-button link>
          <el-avatar fit="cover" :size="30" :src="avatar">
            {{ avatarText }}
          </el-avatar>
        </el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item>{{ nickname }}</el-dropdown-item>
            <el-dropdown-item divided @click="logout()">退出</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script lang="ts" setup>
import router from '@/router'
import {post} from '@/utils/request'
import {authStore} from '@/store/system'

const props = defineProps<{ collapse: boolean }>()
const emits = defineEmits(['update:collapse'])
const toggle = () => {
  emits('update:collapse', !props.collapse)
}

const store = authStore()
const nickname = computed(() => store.authInfo.nickname || '')
const avatar = computed(() => store.authInfo.avatar || '')
const avatarText = computed(() => nickname.value.slice(0, 1).toUpperCase() || 'U')

const logout = async () => {
  try {
    const response = await post<any>('/logout')
    if (response.code === 200) {
      ElMessage.success(response.msg)
    }
  } catch {
    // 请求失败时仍清理本地登录态
  } finally {
    const logout = authStore().logout()
    await router.push({path: '/login', query: {...logout}})
  }
}
</script>

<style>
.nav-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
}

.nav-bar .collapse-box .el-button {
  font-size: 23px;
}

.nav-bar .nav-toolbar {
  display: inline-flex;
  justify-content: right;
  align-items: center;
}

.nav-bar .nav-toolbar .el-dropdown .el-image {
  width: 30px;
  height: 30px;
  border-radius: 50%;
}
</style>
