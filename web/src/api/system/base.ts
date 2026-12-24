import type {Page} from '@/model'
import {get, post} from '@/utils/request'

export const baseApi = <T>(module: string) => {
    const base = `/api/${module}`
    return {
        pageList: (data?: any) => post<Page<T[]>>(`${base}/pageList`, {...data}),
        listAll: async (data?: any) => {
            const response = await post<Page<T[]>>(`${base}/pageList`, {size: -1, ...data})
            return response.data.records
        },
        treeList: async (data?: any) => {
            const response = await post<T[]>(`${base}/treeList`, {...data})
            return response.data
        },
        detail: async (id: string) => {
            const response = await get<T>(`${base}/detail`, {id})
            return response.data
        },
        save: (data: T) => post<boolean>(`${base}/save`, data),
        deleted: (ids: string[]) => post<boolean>(`${base}/deleted`, ids)
    }
}
