import {findTreeNode, joinNames} from '@/utils/func'
import {get, post} from '@/utils/request'
import {baseApi} from './base'
import type {User} from './org'
import type {Config} from './meta'

class Menu {
    id: string
    tenantId?: string
    parentId: string
    name: string
    type: number
    icon?: string
    path: string
    component?: string
    perms?: string
    isShow?: number
    isFrame?: number
    isCache?: number
    status?: number
    sort?: number
    createTime?: string
    children?: Menu[]

    constructor() {
        this.id = ''
        this.parentId = ''
        this.type = 0
        this.name = ''
        this.path = ''
        this.isShow = 1
        this.isFrame = 0
        this.isCache = 0
        this.status = 1
        this.sort = 1
    }

    public static treeList(data?: any) {
        return menuApi.treeList(data)
    }

    public static save(data: Menu) {
        return menuApi.save(data)
    }

    public static deleted(ids: string[]) {
        return menuApi.deleted(ids)
    }

    public static getParent(parentId?: string, treeList?: Menu[]): Menu | null {
        return findTreeNode(treeList, parentId)
    }

    public static getParentName(parentId: string, treeList: Menu[]): string | null {
        return this.getParent(parentId, treeList)?.name ?? null
    }
}

const menuApi = baseApi<Menu>('menu')

class Role {
    id: string
    tenantId?: string
    code: string
    name: string
    status?: number
    sort?: number
    createTime?: string

    constructor() {
        this.id = ''
        this.code = ''
        this.name = ''
        this.status = 1
        this.sort = 1
    }

    public static pageList(data: any) {
        return roleApi.pageList(data)
    }

    public static list() {
        return roleApi.listAll()
    }

    public static save(data: Role) {
        return roleApi.save(data)
    }

    public static deleted(ids: string[]) {
        return roleApi.deleted(ids)
    }

    public static menuList(id: string) {
        return get<Menu[]>('/role/menuList', {id})
    }

    public static authorizeMenu(authorizeIds: string[], authorizedIds: string[]) {
        return post<any>('/role/authorizeMenu', {authorizeIds, authorizedIds})
    }

    public static getName(roleId?: string, roleList: Role[] = []) {
        return joinNames(roleId, roleList)
    }
}

const roleApi = baseApi<Role>('role')

interface DashboardStats {
    userTotal: number
    roleTotal: number
    tenantTotal: number
    regionTotal: number
    deptTotal: number
    dictTotal: number
    configTotal: number
    recentUsers: User[]
    recentConfigs: Config[]
}

class Dashboard {
    public static stats() {
        return get<DashboardStats>('/dashboard/stats')
    }
}

export {Dashboard, Menu, Role}
