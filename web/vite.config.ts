import path from 'path'
import {defineConfig} from 'vite'
import Vue from '@vitejs/plugin-vue'
import Icons from 'unplugin-icons/vite'
import IconsResolver from 'unplugin-icons/resolver'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import {ElementPlusResolver} from 'unplugin-vue-components/resolvers'

const pathSrc = path.resolve(__dirname, './src')
// 后端真实路径：system 域无 /api 前缀（/login、/user/**），ticket 域自带 /api（/api/order/**）
const backend = 'http://127.0.0.1:9202'
const proxyPrefixes = [
    '/login', '/logout', '/permissions', '/captcha',
    '/user', '/role', '/menu', '/dept', '/post', '/tenant', '/region', '/dict', '/config', '/dashboard',
    '/chat', '/rag', '/api'
]
export default defineConfig({
    server: {
        host: '0.0.0.0',
        open: false, // 自动打开浏览器
        proxy: Object.fromEntries(proxyPrefixes.map(prefix => [prefix, {target: backend}]))
    },
    resolve: {
        alias: {
            // 配置路径别名
            '@': pathSrc
        }
    },
    plugins: [
        Vue(),
        AutoImport({
            imports: ['vue', 'vue-router', 'pinia'],
            resolvers: [
                ElementPlusResolver(),
                IconsResolver({
                    prefix: 'Icon'
                })
            ],
            dts: path.resolve(pathSrc, 'auto-imports.d.ts')
        }),
        Components({
            resolvers: [
                IconsResolver({
                    enabledCollections: ['lucide']
                }),
                ElementPlusResolver()
            ],
            dts: path.resolve(pathSrc, 'components.d.ts')
        }),
        Icons({
            autoInstall: true
        })
    ]
})
