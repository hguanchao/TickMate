export interface R<T = any> {
    code: number; // 状态码
    data: T; // 承载数据
    msg: string; // 返回消息
}

export interface Page<T = any> {
    records: T; // 承载数据
    current: number; // 当前页
    size: number; // 页大小
    total: number; // 总条数
}

export interface SearchOption {
    label: string
    value: string | number
}

export interface SearchFormItem {
    prop: string
    label: string
    type?: 'input' | 'select'
    placeholder?: string
    clearable?: boolean
    options?: SearchOption[]
}

export interface TableColumn {
    prop?: string
    label?: string
    width?: string | number
    minWidth?: string | number
    align?: 'left' | 'center' | 'right'
    fixed?: boolean | 'left' | 'right'
    showOverflowTooltip?: boolean
    slot?: string
}

export interface PaginationConfig {
    total: number
    current?: number
    size?: number
    pageSizes?: number[]
    layout?: string
}

export interface DetailItem {
    label: string
    prop?: string
    slot?: string
    formatter?: (data: any) => any
    show?: (data: any) => boolean
    span?: number
}

export interface FormField {
    prop: string
    label: string
    type?: 'input' | 'textarea' | 'select' | 'radio' | 'number' | 'date'
    placeholder?: string
    options?: SearchOption[]
    span?: number
    slot?: string
    componentProps?: Record<string, any>
    show?: (model: any) => boolean
}

export const statusOptions: SearchOption[] = [
    {label: '正常', value: 1},
    {label: '禁用', value: 0}
]

export const yesNoOptions: SearchOption[] = [
    {label: '否', value: 0},
    {label: '是', value: 1}
]
