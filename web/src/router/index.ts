import {authStore} from '@/store/system'
import {createRouter, createWebHashHistory, type RouteRecordRaw} from 'vue-router'

const routes: Array<RouteRecordRaw> = [
    {
        path: '/',
        name: 'root',
        component: () => import('@/components/layout/Default.vue'),
        children: [
            {
                path: '/',
                name: '首页',
                component: () => import('@/view/Home.vue')
            }
        ]
    },
    {
        path: '/login',
        name: '用户登录',
        component: () => import('@/view/Login.vue')
    }
]

const router = createRouter({
    history: createWebHashHistory(),
    routes
})

const meta = import.meta.glob('@/view/**/*.vue')

let isLoad = false
const dynamicRouteNames: string[] = []

const clearDynamicRoutes = () => {
    for (const name of dynamicRouteNames) {
        if (router.hasRoute(name)) {
            router.removeRoute(name)
        }
    }
    dynamicRouteNames.length = 0
    isLoad = false
}

const loadRoutes = (): boolean => {
    clearDynamicRoutes()
    const permissions = authStore().authPermissions
    if (!permissions?.length) return false
    for (const {name, path, component, isCache} of permissions) {
        if (!name || !path || !component) continue
        const parts = component.replace(/^\//, '').split('/')
        const cname = (parts.pop() || '').replace(/^\w/, c => c.toUpperCase())
        const view = meta[`/src/view/${parts.concat(cname).join('/')}.vue`]
        if (!view) continue
        router.addRoute('root', {
            path,
            name,
            component: view as never,
            meta: {cname, isCache}
        })
        dynamicRouteNames.push(name)
    }
    return true
}

router.beforeEach((to, _from, next) => {
    const {accessToken} = authStore().authInfo

    // 未登录：放行登录页，其他页面重定向到登录
    if (!accessToken) {
        clearDynamicRoutes()
        return to.path === '/login'
            ? next()
            : next({path: '/login', query: {redirect: encodeURIComponent(to.fullPath)}})
    }

    // 已登录访问登录页：回到首页
    if (to.path === '/login') return next('/')

    // 动态路由未加载：加载后重新导航
    if (!isLoad) {
        isLoad = loadRoutes()
        if (isLoad) return next({...to, replace: true})
    }

    return next()
})

export default router
