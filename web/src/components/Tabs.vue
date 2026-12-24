<template>
  <div class="tabs-nav">
    <el-tabs ref="tabsRef" type="card" v-model="activePath" @tab-change="change" @tab-remove="remove"
             @contextmenu.prevent.stop="dropdownMenu" style="max-width: 100%">
      <el-tab-pane key="/" label="首页" name="/"/>
      <el-tab-pane v-for="item in tabList" :key="item.path" :label="item.name" :name="item.path" closable/>
    </el-tabs>
    <el-dropdown ref="dropdown" trigger="contextmenu" @command="dropdownCommand"
                 :style="{position: 'fixed', left: dropdownLeft + 'px', top: dropdownTop + 'px'}">
      <div></div>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item command="CloseCurrent">
            <template #default>
              <el-icon>
                <i-lucide-x/>
              </el-icon>
              <span> 关闭当前</span>
            </template>
          </el-dropdown-item>
          <el-dropdown-item command="CloseOther">
            <template #default>
              <el-icon>
                <i-lucide-circle-x/>
              </el-icon>
              <span> 关闭其他</span>
            </template>
          </el-dropdown-item>
          <el-dropdown-item command="CloseLeft">
            <template #default>
              <el-icon>
                <i-lucide-arrow-left/>
              </el-icon>
              <span> 关闭左侧</span>
            </template>
          </el-dropdown-item>
          <el-dropdown-item command="CloseRight">
            <template #default>
              <el-icon>
                <i-lucide-arrow-right/>
              </el-icon>
              <span> 关闭右侧</span>
            </template>
          </el-dropdown-item>
          <el-dropdown-item command="CloseAll">
            <template #default>
              <el-icon>
                <i-lucide-circle-x/>
              </el-icon>
              <span> 关闭全部</span>
            </template>
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>

<script lang="ts" setup>
import {authStore} from '@/store/system.ts'
import type {TabsInstance} from 'element-plus'

const route = useRoute()
const router = useRouter()
const tabsRef = ref<TabsInstance>()
const tabList = ref<any>([])
const activePath = ref<string>('')
const {userId} = authStore().authInfo

const add = (name: string, path: string) => {
  const notTab = tabList.value.findIndex(item => item.path === path) == -1
  if (notTab) {
    tabList.value.push({name, path})
    localStorage.setItem(userId + '_ls_tabs', JSON.stringify(tabList.value))
  }
}

const change = (path: string | number) => {
  activePath.value = path as string
  router.push(activePath.value)
}

const remove = (path: string | number) => {
  let openTabs = tabList.value
  let currentTab = activePath.value
  if (path == currentTab) {
    openTabs.forEach((item, index) => {
      if (item.path === path) {
        const nextTab = openTabs[index + 1] || openTabs[index - 1]
        if (nextTab) {
          currentTab = nextTab.path
        }
      }
    })
  }
  openTabs = tabList.value.filter(item => item.path !== path)
  if (openTabs.length === 0) {
    // 标签列表中没有标签 默认选中首页
    currentTab = '/'
  }
  tabList.value = openTabs
  localStorage.setItem(userId + '_ls_tabs', JSON.stringify(tabList.value))
  change(currentTab)
}

const dropdown = ref()
const dropdownLeft = ref(0)
const dropdownTop = ref(0)
const rightKeyActiveTab = ref('')
const dropdownMenu = (event: MouseEvent) => {
  const target = (event.target as HTMLElement | null)?.closest('.el-tabs__item') as HTMLElement | null
  const tabName = target?.id?.startsWith('tab-') ? target.id.slice(4) : ''
  // 如果右键选中的标签为首页或空白区域 不做任何操作
  if (!tabName || tabName === '/') {
    return
  }
  rightKeyActiveTab.value = tabName
  dropdownLeft.value = event.clientX
  dropdownTop.value = event.clientY
  dropdown.value?.handleOpen()
}

const dropdownCommand = (command) => {
  if (!rightKeyActiveTab.value) return
  switch (command) {
    case 'CloseCurrent':
      remove(rightKeyActiveTab.value)
      break
    case 'CloseLeft':
      const leftIndex = tabList.value.findIndex(item => item.path === rightKeyActiveTab.value)
      // 判断是否为第一个 如果是则不操作
      if (leftIndex !== 0) {
        const sliceTabList = tabList.value.slice(leftIndex, tabList.value.length)
        const activeTabIndex = sliceTabList.findIndex(item => item.path === activePath.value)
        // 关闭后为最后一个标签 或 关闭后左侧没有选中的标签
        if (leftIndex === tabList.value.length - 1 || activeTabIndex === -1) {
          activePath.value = rightKeyActiveTab.value
        }
        // 然后再删除左侧所有标签
        tabList.value = sliceTabList
      }
      break
    case 'CloseRight':
      const rightIndex = tabList.value.findIndex(item => item.path === rightKeyActiveTab.value)
      // 判断是否为最后一个 如果是则不操作
      if (rightIndex != tabList.value.length - 1) {
        const sliceTabList = tabList.value.slice(0, rightIndex + 1)
        const activeTabIndex = sliceTabList.findIndex(item => item.path === activePath.value)
        // 关闭后右侧没有选中的标签 或 选中标签位置大于右键选中的标签
        if (activeTabIndex === -1 || activeTabIndex > rightIndex) {
          activePath.value = rightKeyActiveTab.value
        }
        tabList.value = sliceTabList
      }
      break
    case 'CloseOther':
      activePath.value = rightKeyActiveTab.value
      tabList.value = tabList.value.filter(item => item.path === rightKeyActiveTab.value)
      break
    case 'CloseAll':
      activePath.value = '/'
      tabList.value = []
      break
  }
  localStorage.setItem(userId + '_ls_tabs', JSON.stringify(tabList.value))
  change(activePath.value)
}

let removeTabsWheelListener: (() => void) | undefined

// Element Plus 横向 tabs 只消费 deltaX，普通鼠标滚轮需要把 deltaY 转成横向滚动
const handleTabsWheel = (event: WheelEvent) => {
  if (event.deltaX || !event.deltaY) {
    return
  }
  const nav = tabsRef.value?.tabNavRef?.tabListRef
  const navScroll = nav?.parentElement
  if (!nav || !navScroll || nav.scrollWidth <= navScroll.clientWidth) {
    return
  }
  event.preventDefault()
  nav.dispatchEvent(new WheelEvent('wheel', {
    bubbles: true,
    cancelable: true,
    deltaX: event.deltaY,
    deltaY: 0,
    clientX: event.clientX,
    clientY: event.clientY,
    screenX: event.screenX,
    screenY: event.screenY,
    ctrlKey: event.ctrlKey,
    shiftKey: event.shiftKey,
    altKey: event.altKey,
    metaKey: event.metaKey
  }))
}

const bindTabsWheel = () => {
  removeTabsWheelListener?.()
  const nav = tabsRef.value?.tabNavRef?.tabListRef
  if (!nav) {
    removeTabsWheelListener = undefined
    return
  }
  nav.addEventListener('wheel', handleTabsWheel, {passive: false})
  removeTabsWheelListener = () => nav.removeEventListener('wheel', handleTabsWheel)
}

watch(() => tabList.value.length, () => nextTick(() => bindTabsWheel()))

onBeforeUnmount(() => removeTabsWheelListener?.())

onBeforeRouteUpdate((route) => {
  const name = route.name as string
  const path = route.path as string
  activePath.value = path
  if (path != '/') {
    add(name, path)
  }
})

onMounted(() => {
  const name = route.name as string
  const path = route.path as string
  activePath.value = path ? path : '/'
  // 从会话存储中获取标签列表
  const storageTabList = localStorage.getItem(userId + '_ls_tabs')
  if (storageTabList) {
    try {
      const parsed = JSON.parse(storageTabList)
      tabList.value = Array.isArray(parsed)
          ? parsed.filter(item => item && typeof item.path === 'string' && typeof item.name === 'string')
          : []
    } catch {
      localStorage.removeItem(userId + '_ls_tabs')
      tabList.value = []
    }
  } else if (activePath.value !== '/') {
    add(name, path)
  }
  nextTick(() => bindTabsWheel())
})
</script>

<style>
.tabs-nav {
  width: 100%;
  height: 39px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: var(--tk-border);
}

.tabs-nav .el-tabs--card .el-tabs__header,
.tabs-nav .el-tabs--card .el-tabs__header .el-tabs__nav,
.tabs-nav .el-tabs--card .el-tabs__header .el-tabs__item {
  margin: 0;
  border: none;
}

.tabs-nav .el-dropdown {
  color: unset;
}
</style>
