<template>
  <template v-for="menu in menuList">
    <el-sub-menu v-if="menu.children && menu.children.length > 0" :index="menu.id" :key="menu.path">
      <template #title>
        <el-icon v-if="menu.icon">
          <menu-icon :name="menu.icon"/>
        </el-icon>
        <span>{{ menu.name }}</span>
      </template>
      <menuItem :menu-list="menu.children"/>
    </el-sub-menu>
    <el-menu-item v-else :index="menu.path">
      <el-icon v-if="menu.icon">
        <menu-icon :name="menu.icon"/>
      </el-icon>
      <template #title>{{ menu.name }}</template>
    </el-menu-item>
  </template>
</template>

<script setup lang="ts">
import type {PropType} from 'vue'
import {Menu} from '@/api/system'
import MenuIcon from '@/components/MenuIcon.vue'

defineProps({
  menuList: {
    type: Array as PropType<Menu[]>,
    default: () => []
  }
})
</script>

<style scoped>

</style>