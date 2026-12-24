import {createApp} from 'vue'
import App from './App.vue'
// 引入路由
import router from './router'
// 引入pinia状态管理
import {createPinia} from 'pinia'
import persistedstate from 'pinia-plugin-persistedstate'
// 引入element-plus的css
import 'element-plus/dist/index.css'
// 全局进度条样式
import 'nprogress/nprogress.css';
// 默认系统style css（需在element-plus之后引入以覆盖主题变量）
import './style.css'

const app = createApp(App)
const pinia = createPinia()
pinia.use(persistedstate)
app.use(pinia).use(router).mount('#app')