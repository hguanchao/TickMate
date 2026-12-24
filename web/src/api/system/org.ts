import {findTreeNode, joinNames} from '@/utils/func'
import {get, post} from '@/utils/request'
import {baseApi} from './base'

class Dept {
    id: string
    parentId: string
    tenantId?: string
    code: string
    name: string
    status?: number
    sort?: number
    createTime?: string
    children?: Dept[]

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

class Post {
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

class User {
    id: string
    tenantId?: string
    account: string
    nickname: string
    avatar?: string
    email?: string
    phone?: string
    birthday?: string
    gender?: number
    address?: string
    isSuper?: number
    status?: number
    createTime?: string
    deptId: string
    postId: string
    roleId: string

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

class Tenant {
    id: string
    code: string
    name: string
    status?: number
    createUser?: string
    createTime?: string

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

export {Dept, Post, Tenant, User}
