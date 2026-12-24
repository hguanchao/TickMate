import type {Page} from '@/model'
import {get, post} from '@/utils/request'
import {findTreeNode, joinNames} from '@/utils/func'

const baseApi = <T>(module: string) => {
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

class Dept {
    id: string // 数据id
    parentId: string // 父部门id
    tenantId?: string // 租户编码
    code: string // 部门编码
    name: string // 部门名称
    status?: number // 部门状态 0=禁用 1=正常
    sort?: number // 显示顺序
    createTime?: string // 创建时间
    children?: Dept[] // 子节点

    constructor() {
        this.id = ''
        this.parentId = ''
        this.code = ''
        this.name = ''
        this.status = 1
        this.sort = 1
    }

    public static treeList(data?: any) {
        return deptApi.treeList(data)
    }

    public static save(data: Dept) {
        return deptApi.save(data)
    }

    public static deleted(ids: string[]) {
        return deptApi.deleted(ids)
    }

    public static getName(deptId?: string, treeList?: Dept[]) {
        return this.getParent(deptId, treeList)?.name
    }

    public static getParent(parentId?: string, treeList?: Dept[]): Dept | null {
        return findTreeNode(treeList, parentId)
    }

    public static getParentName(parentId: string, treeList: Dept[]): string | null {
        return this.getParent(parentId, treeList)?.name ?? null
    }
}

const deptApi = baseApi<Dept>('dept')

class Menu {
    id: string // 菜单id
    tenantId?: string // 租户编码
    parentId: string // 父菜单id
    name: string // 菜单名称
    type: number // 菜单类型 0=目录 1=菜单 2=按钮
    icon?: string // 菜单图标
    path: string // 路由地址
    component?: string // 组件路径
    perms?: string // 权限标识
    isShow?: number // 是否显示 0=隐藏 1=显示
    isFrame?: number // 是否为外链 0=否 1=是
    isCache?: number // 是否缓存 0=不缓存 1=缓存
    status?: number // 菜单状态 0=停用 1=正常
    sort?: number // 显示顺序
    createTime?: string // 创建时间
    children?: Menu[] // 子节点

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

class Post {
    id: string // 数据id
    tenantId?: string // 租户编码
    code: string // 岗位编码
    name: string // 岗位名称
    status?: number // 岗位状态 0=停用 1=正常
    sort?: number // 显示顺序
    createTime?: string // 创建时间

    constructor() {
        this.id = ''
        this.code = ''
        this.name = ''
        this.status = 1
        this.sort = 1
    }

    public static pageList(data: any) {
        return postApi.pageList(data)
    }

    public static list() {
        return postApi.listAll()
    }

    public static save(data: Post) {
        return postApi.save(data)
    }

    public static deleted(ids: string[]) {
        return postApi.deleted(ids)
    }

    public static getName(postIds?: string, postList?: Post[]): string {
        return joinNames(postIds, postList)
    }
}

const postApi = baseApi<Post>('post')

class Role {
    id: string // 数据id
    tenantId?: string // 租户编码
    code: string // 角色编码
    name: string // 角色名称
    status?: number // 角色状态 0=停用 1=正常
    sort?: number // 显示顺序
    createTime?: string // 创建时间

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

class Tenant {
    id: string
    code: string // 租户编码
    name: string // 租户名称
    status?: number // 租户状态 0=禁用 1=正常
    createUser?: string // 创建人
    createTime?: string // 创建时间

    constructor() {
        this.id = ''
        this.code = ''
        this.name = ''
        this.status = 1
    }

    public static pageList(data?: any) {
        return tenantApi.pageList(data)
    }

    public static async list(data?: any) {
        const response = await post<Tenant[]>('/tenant/list', {...data})
        return response.data
    }

    public static save(data: Tenant) {
        return tenantApi.save(data)
    }

    public static deleted(ids: string[]) {
        return tenantApi.deleted(ids)
    }

    public static getName(code?: string, list?: Tenant[]): string {
        if (code && list) {
            return list.find(item => item.code === code)?.name || ''
        }
        return ''
    }
}

const tenantApi = baseApi<Tenant>('tenant')

class User {
    id: string // 用户id
    tenantId?: string // 租户编码
    account: string // 用户账号
    nickname: string // 昵称
    avatar?: string // 头像
    email?: string // 邮箱
    phone?: string // 手机号码
    birthday?: string // 生日
    gender?: number // 性别 1=男 2=女
    address?: string // 地址
    isSuper?: number // 超级管理员 0=否 1=是
    status?: number // 账号状态 0=禁用 1=正常
    createTime?: string // 创建时间
    deptId: string // 所属部门id
    postId: string // 在职岗位id
    roleId: string // 授权角色

    constructor() {
        this.id = ''
        this.account = ''
        this.nickname = ''
        this.email = ''
        this.phone = ''
        this.birthday = ''
        this.status = 1
        this.deptId = ''
        this.postId = ''
        this.roleId = ''
    }

    public static pageList(data: any) {
        return userApi.pageList(data)
    }

    public static detail(id: string) {
        return userApi.detail(id)
    }

    public static save(data: User) {
        return userApi.save(data)
    }

    public static deleted(ids: string[]) {
        return userApi.deleted(ids)
    }

    public static authorizeRole(authorizeIds: string[], authorizedIds: string[]) {
        return post<any>('/user/authorizeRole', {authorizeIds, authorizedIds})
    }
}

const userApi = baseApi<User>('user')

class Region {
    id: string
    parentId: string // 父级id
    name: string // 区域名称
    code: string // 区域编码
    sort?: number // 排序
    status?: number // 状态 0=禁用 1=正常
    isLeaf?: boolean // 是否存在子节点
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

export {Config, Dashboard, Dept, Dict, Menu, Post, Region, Role, Tenant, User}
