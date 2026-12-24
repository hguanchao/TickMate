import router from '@/router'
import type {R} from '@/model'
import NProgress from 'nprogress'
import {authStore} from '@/store/system'
import axios, {type AxiosRequestConfig} from 'axios'

const instance = axios.create({timeout: 12000})

NProgress.configure({
    easing: 'ease',
    speed: 500,
    showSpinner: false,
    trickleSpeed: 200,
    minimum: 0.3
})

const errMsg = (error: any) => error?.response?.data?.msg || error?.message || '请求失败'

instance.interceptors.request.use(
    (request) => {
        const {tokenHeader, tokenPrefix, accessToken} = authStore().authInfo
        if (accessToken?.trim()) {
            request.headers[tokenHeader || 'Authorization'] = `${(tokenPrefix || 'Bearer').trim()} ${accessToken.trim()}`
        }
        NProgress.start()
        return request
    },
    (error: any) => {
        ElMessage.error(errMsg(error))
        NProgress.done()
        return Promise.reject(error)
    }
)

instance.interceptors.response.use(
    (response) => {
        const {code, msg} = response.data
        if (code !== 200) {
            ElMessage.error(msg)
        }
        NProgress.done()
        return response.data
    },
    async (error) => {
        const status = error?.response?.status
        const msg = error?.response?.data?.msg
        if (status === 401) {
            ElMessage.error(msg || '登录已过期，请重新登录')
            const logout = authStore().logout()
            await router.push({path: '/login', query: {...logout}})
        } else if (status === 404) {
            ElMessage.error('404 请求未找到')
        } else if (status === 503) {
            ElMessage.error('服务器维护中，请稍后再试')
        } else {
            ElMessage.error(msg || error?.message || '请求失败')
        }
        NProgress.done()
        return Promise.reject(error)
    }
)

const get = <T>(url: string, data?: any, config?: AxiosRequestConfig): Promise<R<T>> => {
    return instance.get(url, {params: data, ...config})
}

const post = <T>(url: string, data?: any, config?: AxiosRequestConfig): Promise<R<T>> => {
    return instance.post(url, data, config)
}

export {get, post}
