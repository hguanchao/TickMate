<template>
  <div class="menu-bar">
    <el-scrollbar>
      <el-menu router unique-opened popper-effect="light" :default-active="route.path" :collapse="collapse">
        <el-menu-item class="title" index="/">
          <el-icon v-if="collapse">
            <i-lucide-layers/>
          </el-icon>
          <template #title>
            <el-icon>
              <i-lucide-layers/>
            </el-icon>
            <span>TickMate</span>
          </template>
        </el-menu-item>

        <menu-item :menu-list="menuList"/>
      </el-menu>
    </el-scrollbar>
  </div>
</template>

<script lang="ts" setup>
import {buildTree} from '@/utils/func'
import {authStore} from "@/store/system";

const route = useRoute()
const menuList = computed(() => buildTree(authStore().authPermissions, '0'))
defineProps<{ collapse: boolean }>()
</script>

<style scoped>
.menu-bar {
  height: 100vh;
}

.menu-bar .title {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 100%;
}

.menu-bar .el-menu {
  border: none;
}

.menu-bar .el-menu:not(.el-menu--collapse) {
  width: 260px;
}

.menu-bar :deep(.el-menu:not(.el-menu--collapse) .el-menu-item),
.menu-bar :deep(.el-menu:not(.el-menu--collapse) .el-sub-menu__title) {
  margin: 2px 8px;
  border-radius: var(--tk-radius-sm);
}

.menu-bar :deep(.el-menu-item.is-active) {
  background: var(--el-color-primary-light-9);
}
</style>
