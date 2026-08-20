import { createApp } from 'vue'
import App from './App.vue'
import router from '@/router'
import { pinia } from '@/stores'
// import { setupMock } from '@/mock'  // 已关闭 Mock 拦截：接入真实后端 API 后避免 originalAdapter 冲突
import '@/styles/global.css'
// Iconfont：文言斩 项目图标库（本地资源，避免外网依赖）
import '@/assets/iconfont/font_5223587_37qclond9e9/iconfont.css'

// dev 模式启用本地 Mock 拦截（已关闭：与真实后端请求冲突，报 originalAdapter is not a function）
// setupMock()

createApp(App).use(pinia).use(router).mount('#app')