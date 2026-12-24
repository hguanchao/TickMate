import type {R} from '@/model'
import type {FormInstance} from 'element-plus'

interface UseTreePageOptions<T> {
    treeList: (data?: any) => Promise<T[]>
    deleted: (ids: string[]) => Promise<R<any>>
    query: Record<string, any>
    deleteMessage: string
    refreshOnReset?: boolean
    afterRefresh?: () => void | Promise<void>
    afterReset?: (query: Record<string, any>) => void | Promise<void>
}

export const useTreePage = <T extends { id: string }>(options: UseTreePageOptions<T>) => {
    const query = ref<any>({...options.query})
    const tableList = ref<T[]>([]) as Ref<T[]>
    const ids = ref<string[]>([])
    const isTableSelect = computed(() => ids.value.length === 0)

    const refresh = async () => {
        tableList.value = await options.treeList(query.value)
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
        if (options.refreshOnReset !== false) return refresh()
    }

    const handleTableSelectionChange = (val: T[]) => {
        ids.value = val.map(item => item.id)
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
        ids,
        isTableSelect,
        refresh,
        search,
        reset,
        handleTableSelectionChange,
        handleDeleteClick
    }
}
