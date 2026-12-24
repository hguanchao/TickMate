import type {R, Page} from '@/model'
import type {FormInstance} from 'element-plus'

interface UseTablePageOptions<T> {
    pageList: (data?: any) => Promise<R<Page<T[]>>>
    deleted: (ids: string[]) => Promise<R<any>>
    query: Record<string, any>
    deleteMessage: string
    pageSize?: number
    afterRefresh?: () => void | Promise<void>
    afterReset?: (query: Record<string, any>) => void | Promise<void>
}

export const useTablePage = <T>(options: UseTablePageOptions<T>) => {
    const query = ref<any>({
        ...options.query,
        current: 1,
        size: options.pageSize ?? 10
    })
    const tableList = ref<T[]>([]) as Ref<T[]>
    const pageTotal = ref(0)
    const pagination = computed(() => ({
        total: pageTotal.value,
        current: query.value.current,
        size: query.value.size
    }))
    const ids = ref<string[]>([])
    const isTableSelect = computed(() => ids.value.length === 0)

    const refresh = async () => {
        const response = await options.pageList(query.value)
        const {records, current, size, total} = response.data
        tableList.value = records as T[]
        query.value.current = current
        query.value.size = size
        pageTotal.value = total
        await options.afterRefresh?.()
    }

    const search = (formEl?: FormInstance) => {
        if (!formEl) return
        return refresh()
    }

    const reset = async (formEl?: FormInstance) => {
        if (!formEl) return
        formEl.resetFields()
        await options.afterReset?.(query.value)
        return refresh()
    }

    const handleTableSelectionChange = (val: T[]) => {
        ids.value = val.map(item => String((item as any).id ?? ''))
    }

    const handlePaginationChange = (pagination?: { current?: number; size?: number }) => {
        if (pagination) {
            if (pagination.current != null) query.value.current = pagination.current
            if (pagination.size != null) query.value.size = pagination.size
        }
        return refresh()
    }

    const handleDeleteClick = (deleteIds: string[]) => {
        return ElMessageBox.confirm(options.deleteMessage, '提示', {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
        }).then(async () => {
            const {code, msg} = await options.deleted(deleteIds)
            if (code === 200) {
                ElMessage.success(msg)
                ids.value = []
                await refresh()
            }
        }).catch(() => {
        })
    }

    return {
        query,
        tableList,
        pagination,
        ids,
        isTableSelect,
        refresh,
        search,
        reset,
        handleTableSelectionChange,
        handlePaginationChange,
        handleDeleteClick
    }
}
