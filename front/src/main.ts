import { createApp } from 'vue'
import App from './App.vue'
import router from '@/router'
import { pinia } from '@/stores'
import '@/styles/global.css'
// Iconfont：文言斩 项目图标库（本地资源，避免外网依赖）
import '@/assets/iconfont/font_5223587_37qclond9e9/iconfont.css'

createApp(App).use(pinia).use(router).mount('#app')
