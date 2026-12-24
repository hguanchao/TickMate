<template>
  <el-row class="main-container">
    <el-col class="right-col dashboard">
      <el-card shadow="never" class="hero-card" v-loading="loading">
        <div class="hero-top">
          <div>
            <div class="hero-title">智能票务工作台</div>
            <div class="hero-subtitle">对话式景点门票购票平台：政策 RAG 问答 · HITL 订单确认 · 放票订阅 · 评测驱动迭代。</div>
          </div>
          <div class="hero-actions">
            <span class="refresh-time">最近刷新：{{ refreshedAt || '-' }}</span>
            <el-button type="primary" @click="refreshDashboard">刷新数据</el-button>
          </div>
        </div>
        <div class="hero-tags">
          <el-tag>系统管理</el-tag>
          <el-tag type="success">权限体系</el-tag>
          <el-tag type="warning">配置中心</el-tag>
        </div>
        <div class="hero-links">
          <el-button plain type="primary" @click="goto('/ticket/chat')">
            <template #icon>
              <el-icon>
                <i-lucide-sparkles/>
              </el-icon>
            </template>
            对话购票
          </el-button>
          <el-button plain @click="goto('/ticket/order')">
            <template #icon>
              <el-icon>
                <i-lucide-credit-card/>
              </el-icon>
            </template>
            订单管理
          </el-button>
          <el-button plain @click="goto('/ticket/subscription')">
            <template #icon>
              <el-icon>
                <i-lucide-bell/>
              </el-icon>
            </template>
            放票订阅
          </el-button>
          <el-button plain @click="goto('/ticket/policy')">
            <template #icon>
              <el-icon>
                <i-lucide-file-text/>
              </el-icon>
            </template>
            政策知识库
          </el-button>
          <el-button plain @click="goto('/ticket/eval')">
            <template #icon>
              <el-icon>
                <i-lucide-chart-column/>
              </el-icon>
            </template>
            评测报告
          </el-button>
        </div>
      </el-card>

      <div class="stats-grid">
        <el-card v-for="item in statCards" :key="item.label" shadow="never" class="stat-card">
          <div class="stat-label">{{ item.label }}</div>
          <div class="stat-value">{{ item.value }}</div>
          <div class="stat-desc">{{ item.desc }}</div>
        </el-card>
      </div>

      <el-row :gutter="16">
        <el-col :xs="24" :lg="12">
          <el-card shadow="never" class="list-card">
            <template #header>
              <div class="card-title">最新用户</div>
            </template>
            <el-table :data="recentUsers" border table-layout="fixed" :header-cell-style="{ background: '#f5f7fa' }">
              <el-table-column label="账号" prop="account"/>
              <el-table-column label="昵称" prop="nickname"/>
              <el-table-column label="状态" align="center">
                <template #default="scope">
                  <status-tag :value="scope.row.status"/>
                </template>
              </el-table-column>
              <el-table-column label="创建时间" prop="createTime"/>
            </el-table>
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="12">
          <el-card shadow="never" class="list-card">
            <template #header>
              <div class="card-title">配置概览</div>
            </template>
            <el-table :data="recentConfigs" border table-layout="fixed" :header-cell-style="{ background: '#f5f7fa' }">
              <el-table-column label="配置名称" prop="name"/>
              <el-table-column label="配置键名" prop="code"/>
              <el-table-column label="内置配置" align="center">
                <template #default="scope">
                  <status-tag :value="scope.row.isInternal" :active-value="1" active-label="是" inactive-label="否" active-type="warning" inactive-type="info"/>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="24">
          <el-card shadow="never" class="list-card">
            <template #header>
              <div class="card-title">基础数据概览</div>
            </template>
            <div class="summary-list">
              <div class="summary-item">
                <span>区域节点数</span>
                <strong>{{ stats.regionTotal }}</strong>
              </div>
              <div class="summary-item">
                <span>部门节点数</span>
                <strong>{{ stats.deptTotal }}</strong>
              </div>
              <div class="summary-item">
                <span>字典节点数</span>
                <strong>{{ stats.dictTotal }}</strong>
              </div>
              <div class="summary-item">
                <span>配置总数</span>
                <strong>{{ stats.configTotal }}</strong>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </el-col>
  </el-row>
</template>

<script setup lang="ts">
import StatusTag from '@/components/StatusTag.vue'
import {Dashboard} from '@/api/system'

interface Stats {
  userTotal: number
  roleTotal: number
  tenantTotal: number
  regionTotal: number
  deptTotal: number
  dictTotal: number
  configTotal: number
}

const loading = ref(false)
const refreshedAt = ref('')
const stats = ref<Stats>({
  userTotal: 0,
  roleTotal: 0,
  tenantTotal: 0,
  regionTotal: 0,
  deptTotal: 0,
  dictTotal: 0,
  configTotal: 0
})
const recentUsers = ref<any[]>([])
const recentConfigs = ref<any[]>([])

// 数字滚动展示：数据返回后从当前值平滑过渡到目标值（尊重“减少动态效果”设置）
const displayStats = reactive<Stats>({
  userTotal: 0,
  roleTotal: 0,
  tenantTotal: 0,
  regionTotal: 0,
  deptTotal: 0,
  dictTotal: 0,
  configTotal: 0
})
let statsRaf: number | undefined

const animateStats = () => {
  const target = {} as Stats
  for (const key of Object.keys(stats.value) as (keyof Stats)[]) {
    target[key] = Number(stats.value[key]) || 0
  }
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    Object.assign(displayStats, target)
    return
  }
  if (statsRaf) cancelAnimationFrame(statsRaf)
  const from = {...displayStats}
  const duration = 600
  const start = performance.now()
  const tick = (now: number) => {
    const progress = Math.min((now - start) / duration, 1)
    const eased = 1 - Math.pow(1 - progress, 3)
    for (const key of Object.keys(target) as (keyof Stats)[]) {
      displayStats[key] = Math.round(from[key] + (target[key] - from[key]) * eased)
    }
    if (progress < 1) {
      statsRaf = requestAnimationFrame(tick)
    }
  }
  statsRaf = requestAnimationFrame(tick)
}

const statCards = computed(() => [
  {label: '后台用户', value: displayStats.userTotal, desc: '系统账号总数'},
  {label: '角色数量', value: displayStats.roleTotal, desc: '权限角色总数'},
  {label: '租户数量', value: displayStats.tenantTotal, desc: '当前租户数'},
  {label: '区域节点', value: displayStats.regionTotal, desc: '行政区域节点总数'},
  {label: '部门节点', value: displayStats.deptTotal, desc: '组织部门节点总数'},
  {label: '字典节点', value: displayStats.dictTotal, desc: '字典树节点总数'},
  {label: '配置数量', value: displayStats.configTotal, desc: '系统配置总数'}
])

const refreshDashboard = async () => {
  loading.value = true
  try {
    const response = await Dashboard.stats()
    const data = response.data
    stats.value = {
      userTotal: data.userTotal,
      roleTotal: data.roleTotal,
      tenantTotal: data.tenantTotal,
      regionTotal: data.regionTotal,
      deptTotal: data.deptTotal,
      dictTotal: data.dictTotal,
      configTotal: data.configTotal
    }
    recentUsers.value = data.recentUsers
    recentConfigs.value = data.recentConfigs
    refreshedAt.value = new Date().toLocaleString('zh-CN', {hour12: false})
    animateStats()
  } catch {
    // 请求拦截器统一提示错误
  } finally {
    loading.value = false
  }
}

const router = useRouter()
const goto = (path: string) => {
  router.push(path)
}

onMounted(() => {
  refreshDashboard()
})

onBeforeUnmount(() => {
  if (statsRaf) cancelAnimationFrame(statsRaf)
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hero-card {
  background: linear-gradient(135deg, #eff6ff 0%, #ffffff 60%);
}

.hero-top {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.hero-title {
  font-size: 24px;
  font-weight: 600;
  color: #1f2937;
}

.hero-subtitle {
  margin-top: 8px;
  color: #6b7280;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #6b7280;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.hero-tags {
  display: flex;
  gap: 8px;
  margin-top: 16px;
  flex-wrap: wrap;
}

.hero-links {
  display: flex;
  gap: 10px;
  margin-top: 18px;
  flex-wrap: wrap;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

/* 7 张统计卡：最后一张跨两列，4+3 排满整行 */
.stat-card:last-child {
  grid-column: span 2;
}

.stat-card {
  animation: tk-fade-up .4s var(--tk-ease-out) backwards;
  transition: transform var(--tk-duration-fast) var(--tk-ease-out),
              box-shadow var(--tk-duration-fast) var(--tk-ease-out);
}

.stat-card:nth-child(2) { animation-delay: .04s; }
.stat-card:nth-child(3) { animation-delay: .08s; }
.stat-card:nth-child(4) { animation-delay: .12s; }
.stat-card:nth-child(5) { animation-delay: .16s; }
.stat-card:nth-child(6) { animation-delay: .2s; }
.stat-card:nth-child(7) { animation-delay: .24s; }

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--el-box-shadow-light);
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }

  .stat-card:last-child {
    grid-column: span 1;
  }
}

.stat-label {
  color: #6b7280;
  font-size: 13px;
}

.stat-value {
  margin-top: 10px;
  font-size: 30px;
  line-height: 1;
  font-weight: 700;
  color: #111827;
}

.stat-desc {
  margin-top: 10px;
  color: #9ca3af;
  font-size: 12px;
}

.list-card {
  height: 100%;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
}

.summary-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
}

.summary-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  background: var(--tk-bg-page);
  border-radius: var(--tk-radius-block);
  color: #475569;
}

.summary-item strong {
  color: #0f172a;
  font-size: 20px;
}

@media (max-width: 900px) {
  .hero-top {
    flex-direction: column;
  }

  .hero-actions {
    justify-content: flex-start;
  }
}
</style>
