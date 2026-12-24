import axios from 'axios'
import router from '@/router'
import type {Menu} from '@/api/system'

interface AuthInfo {
    userId?: string // 用户id
    tenantId?: string // 租户编码
    account?: string // 用户账号
    nickname?: string // 昵称
    avatar?: string // 头像
    isSuper?: number // 是否超管 0=否 1=是
    tokenHeader?: string // 认证请求头名称
    tokenPrefix?: string // 访问令牌前缀
    accessToken?: string // 访问令牌
}

export const authStore = defineStore('authStore', {
    state: (): { authInfo: AuthInfo; authPermissions: Menu[] } => ({
        authInfo: {},
        authPermissions: []
    }),
    actions: {
        async login(form: any): Promise<boolean> {
            const headers = form.grantType === 'captcha' ? {'Captcha-Code': form.captchaCode} : {}
            try {
                let response = await axios.post<any>('/login', {
                    tenantId: form.tenantId,
                    grantType: form.grantType,
                    account: form.account,
                    password: form.password
                }, {headers: {'Content-Type': 'application/x-www-form-urlencoded', ...headers}})
                if (response.data?.code !== 200) {
                    ElMessage.error(response.data?.msg || '登录失败')
                    return false
                }
                this.authInfo = {...response.data.data}

                const perHeaders: Record<string, string> = {
                    'Content-Type': 'application/x-www-form-urlencoded'
                }
                if (this.authInfo.accessToken) {
                    perHeaders[this.authInfo.tokenHeader || 'Authorization'] = `${(this.authInfo.tokenPrefix || 'Bearer')} ${this.authInfo.accessToken}`
                }
                response = await axios.get<any>('/permissions', {
                    headers: perHeaders,
                    params: {grantType: form.grantType}
                })
                if (response.data?.code !== 200) {
                    ElMessage.error(response.data?.msg || '权限加载失败')
                    this.$reset()
                    return false
                }
                this.authPermissions = response.data.data || []
                const redirect = router.currentRoute.value.query?.redirect
                try {
                    await router.push(redirect ? decodeURIComponent(`${redirect}`) : '/')
                } catch {
                    await router.push('/')
                }
                return true
            } catch (error: any) {
                ElMessage.error(error?.response?.data?.msg || error?.message || '未知错误')
                this.$reset()
                return false
            }
        },
        logout(path?: string) {
            this.$reset()
            Object.keys(localStorage)
                .filter(key => !key.endsWith('_ls_tabs'))
                .forEach(key => localStorage.removeItem(key))
            const current = path || router.currentRoute.value.fullPath
            if (current && current !== '/') {
                return {redirect: encodeURIComponent(current)}
            }
        },
        isSuperAdmin() {
            return this.authInfo.isSuper === 1 && this.authInfo.tenantId === '000000'
        }
    },
    persist: [
        {key: 'ls_auth_info', storage: localStorage, pick: ['authInfo']},
        {key: 'ls_auth_permissions', storage: localStorage, pick: ['authPermissions']}
    ]
})
