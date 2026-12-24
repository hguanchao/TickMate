import {findTreeNode} from '@/utils/func'
import {post} from '@/utils/request'
import {baseApi} from './base'

class Region {
    id: string
    parentId: string
    name: string
    code: string
    sort?: number
    status?: number
    isLeaf?: boolean
    createTime?: string
    children?: Region[]

    constructor() {
        this.id = ''
        this.parentId = ''
        this.name = ''
        this.code = ''
        this.sort = 1
        this.status = 1
    }

    public static treeList(data?: any) {
        return regionApi.treeList(data)
    }

    public static async lazyList(data?: any) {
        const response = await post<Region[]>('/region/lazyList', {...data})
        return response.data
    }

    public static save(data: Region) {
        return regionApi.save(data)
    }

    public static deleted(ids: string[]) {
        return regionApi.deleted(ids)
    }

    public static getParent(parentId?: string, treeList?: Region[]): Region | null {
        return findTreeNode(treeList, parentId)
    }

    public static getParentName(parentId: string, treeList: Region[]): string | null {
        return this.getParent(parentId, treeList)?.name || null
    }

    public static getName(id?: string, treeList?: Region[]): string {
        return this.getParent(id, treeList)?.name || ''
    }
}

const regionApi = baseApi<Region>('region')

class Dict {
    id: string
    tenantId?: string
    parentId: string
    code: string
    label: string
    value?: string
    sort?: number
    createTime?: string
    children?: Dict[]

    constructor() {
        this.id = ''
        this.parentId = ''
        this.code = ''
        this.label = ''
        this.value = ''
        this.sort = 1
    }

    public static treeList(data?: any) {
        return dictApi.treeList(data)
    }

    public static pageList(data?: any) {
        return dictApi.pageList(data)
    }

    public static save(data: Dict) {
        return dictApi.save(data)
    }

    public static deleted(ids: string[]) {
        return dictApi.deleted(ids)
    }

    public static getParent(parentId?: string, treeList?: Dict[]): Dict | null {
        return findTreeNode(treeList, parentId)
    }

    public static getParentLabel(parentId: string, treeList: Dict[]): string | null {
        return this.getParent(parentId, treeList)?.label || null
    }
}

const dictApi = baseApi<Dict>('dict')

class Config {
    id: string
    tenantId?: string
    name: string
    code: string
    value: string
    isInternal: number
    createTime?: string

    constructor() {
        this.id = ''
        this.name = ''
        this.code = ''
        this.value = ''
        this.isInternal = 0
    }

    public static pageList(data?: any) {
        return configApi.pageList(data)
    }

    public static save(data: Config) {
        return configApi.save(data)
    }

    public static deleted(ids: string[]) {
        return configApi.deleted(ids)
    }
}

const configApi = baseApi<Config>('config')

export {Config, Dict, Region}
