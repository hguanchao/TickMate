import type {TagProps} from 'element-plus'
import type {SearchOption} from '@/model'

// ==================== 选项与字典映射 ====================

/** 任务模式（查询条件使用后端 TaskVO 的数字取值：1=自主规划 2=笔记复刻） */
export const taskModeOptions: SearchOption[] = [
    {label: '自主规划', value: 1},
    {label: '笔记复刻', value: 2}
]

/** 任务状态（后端 TaskStatus 的取值） */
export const taskStatusOptions: SearchOption[] = [
    {label: '待执行', value: 0},
    {label: '执行中', value: 1},
    {label: '成功', value: 2},
    {label: '完成但有警告', value: 3},
    {label: '失败', value: 4},
    {label: '已取消', value: 5}
]

/** 出行节奏选项 */
export const paceOptions: SearchOption[] = [
    {label: '轻松', value: 'RELAXED'},
    {label: '适中', value: 'NORMAL'},
    {label: '紧凑', value: 'INTENSE'}
]

/** 住宿偏好选项 */
export const accommodationOptions: SearchOption[] = [
    {label: '青旅', value: 'HOSTEL'},
    {label: '经济', value: 'ECONOMY'},
    {label: '舒适', value: 'COMFORT'},
    {label: '豪华', value: 'LUXURY'}
]

/** 预算口径选项 */
export const budgetScopeOptions: SearchOption[] = [
    {label: '总预算', value: 'TOTAL'},
    {label: '人均预算', value: 'PER_PERSON'},
    {label: '每日预算', value: 'PER_DAY'}
]

const NODE_NAME_MAP: Record<string, string> = {
    intention: '意图解析',
    xhs: '小红书调研',
    amap: '高德调研',
    ticket: '票务查询',
    planner: '行程编排',
    note_input_parse: '输入解析',
    note_fetch: '笔记读取',
    note_understand: '笔记理解',
    note_planner: '复刻编排',
    coverage_check: '景点覆盖校验',
    budget: '预算核算',
    review: '质检',
    finalize: '结果汇总'
}

const EVENT_TYPE_MAP: Record<number, string> = {
    1: '任务开始',
    2: '任务完成',
    3: '任务失败',
    4: '任务取消',
    5: '节点开始',
    6: '节点完成',
    7: '节点失败'
}

const PLAN_ITEM_TYPE_MAP: Record<string, string> = {
    ATTRACTION: '景点',
    MEAL: '餐饮',
    HOTEL: '酒店',
    TRANSPORT: '交通',
    TRANSPORT_LONG_DISTANCE: '城际交通',
    REST: '休息',
    OTHER: '其他'
}

const TRANSPORT_MODE_MAP: Record<string, string> = {
    DRIVING: '驾车',
    WALKING: '步行',
    TRANSIT: '公交地铁',
    BICYCLING: '骑行'
}

const REVIEW_ISSUE_TYPE_MAP: Record<string, string> = {
    TIME_CONFLICT: '时间冲突',
    OVER_PACKED: '安排过满',
    ROUTE_DETOUR: '路线绕远',
    OVER_BUDGET: '预算超支',
    MISSING_INFO: '信息缺失',
    DUPLICATE: '重复安排',
    CLOSED_DAY: '闭馆/休息日',
    NOTE_COVERAGE: '景点缺失',
    OTHER: '其他问题'
}

const REVIEW_SEVERITY_MAP: Record<string, string> = {
    ERROR: '错误',
    WARNING: '警告'
}

// ==================== 展示辅助函数 ====================

export const taskModeLabel = (mode?: number | string) => {
    if (mode === 1 || mode === '1') return '自主规划'
    if (mode === 2 || mode === '2') return '笔记复刻'
    return '-'
}

export const taskModeTagType = (mode?: number): TagProps['type'] => {
    return mode === 2 ? 'warning' : 'primary'
}

export const taskStatusLabel = (status?: number) => {
    return taskStatusOptions.find(item => item.value === status)?.label || '-'
}

export const taskStatusTagType = (status?: number): TagProps['type'] => {
    switch (status) {
        case 2:
            return 'success'
        case 1:
        case 3:
            return 'warning'
        case 4:
            return 'danger'
        default:
            return 'info'
    }
}

export const nodeNameLabel = (code?: string) => {
    if (!code) return '-'
    return NODE_NAME_MAP[code] || code
}

export const nodeStatusLabel = (status?: number) => {
    switch (status) {
        case 1:
            return '执行中'
        case 2:
            return '成功'
        case 3:
            return '失败'
        case 4:
            return '跳过'
        default:
            return '-'
    }
}

export const nodeStatusTagType = (status?: number): TagProps['type'] => {
    switch (status) {
        case 2:
            return 'success'
        case 1:
            return 'warning'
        case 3:
            return 'danger'
        default:
            return 'info'
    }
}

export const eventTypeLabel = (type?: number) => {
    return type == null ? '-' : (EVENT_TYPE_MAP[type] || `事件${type}`)
}

export const eventTypeTagType = (type?: number): TagProps['type'] => {
    switch (type) {
        case 2:
        case 6:
            return 'success'
        case 3:
        case 7:
            return 'danger'
        case 4:
            return 'info'
        default:
            return 'primary'
    }
}

export const planItemTypeLabel = (type?: string) => {
    return type ? (PLAN_ITEM_TYPE_MAP[type] || type) : '行程'
}

export const planItemTypeTagType = (type?: string): TagProps['type'] => {
    switch (type) {
        case 'ATTRACTION':
            return 'success'
        case 'MEAL':
            return 'warning'
        case 'HOTEL':
            return 'primary'
        case 'TRANSPORT':
        case 'TRANSPORT_LONG_DISTANCE':
            return 'info'
        default:
            return 'info'
    }
}

export const transportModeLabel = (mode?: string) => {
    return mode ? (TRANSPORT_MODE_MAP[mode] || mode) : ''
}

export const reviewIssueTypeLabel = (type?: string) => {
    return type ? (REVIEW_ISSUE_TYPE_MAP[type] || type) : '问题'
}

export const reviewSeverityLabel = (severity?: string) => {
    return severity ? (REVIEW_SEVERITY_MAP[severity] || severity) : ''
}

/** 把毫秒耗时格式化成易读的秒/分钟文案 */
export const formatDuration = (ms?: number | null) => {
    if (ms == null) return '-'
    if (ms < 1000) return `${ms} 毫秒`
    const seconds = ms / 1000
    if (seconds < 60) return `${seconds.toFixed(1)} 秒`
    const minutes = Math.floor(seconds / 60)
    const rest = Math.round(seconds % 60)
    return `${minutes} 分 ${rest} 秒`
}

/** 把金额格式化成带两位小数的展示文案 */
export const formatMoney = (value?: string | number | null) => {
    if (value === null || value === undefined || value === '') return '-'
    const number = Number(value)
    if (Number.isNaN(number)) return String(value)
    return `¥${number.toFixed(2)}`
}

/** 把对象或 JSON 字符串格式化成缩进好的多行文本，用于详情展示 */
export const prettyJson = (value: any): string => {
    if (value === null || value === undefined || value === '') return '-'
    if (typeof value === 'string') {
        try {
            return JSON.stringify(JSON.parse(value), null, 2)
        } catch {
            return value
        }
    }
    try {
        return JSON.stringify(value, null, 2)
    } catch {
        return String(value)
    }
}
