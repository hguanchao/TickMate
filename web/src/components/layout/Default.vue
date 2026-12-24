<template>
  <el-container style="height: 100%">
    <el-aside width="auto" style="border-right: 1px solid var(--tk-border-color)">
      <menu-bar :collapse="collapse"/>
    </el-aside>

    <el-container>
      <el-header style="border-bottom: 1px solid var(--tk-border-color)">
        <nav-bar v-model:collapse="collapse"/>
      </el-header>
      <div>
        <tabs/>
      </div>
      <el-main>
        <el-scrollbar>
          <router-view v-slot="{ Component, route }">
            <transition name="page-fade" mode="out-in">
              <keep-alive :exclude="components">
                <component :is="Component" :key="route.path"/>
              </keep-alive>
            </transition>
          </router-view>
        </el-scrollbar>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import router from '@/router'

const collapse = ref(false)
const components = router.getRoutes()
    .filter(item => !item.meta.isCache && item.meta.cname)
    .map(item => item.meta.cname) as string[]
</script>

