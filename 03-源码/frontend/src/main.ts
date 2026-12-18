import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import App from './App.vue'
import router from './router'
import './style.css'

// 默认采用小红书官网纯净浅色模式，支持在侧边栏「更多」切换跟随系统 / 浅色 / 深色模式
const savedTheme = localStorage.getItem('rednote_theme') || 'light'
const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
document.documentElement.classList.toggle('dark', savedTheme === 'dark' || (savedTheme === 'auto' && prefersDark))

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus)
app.mount('#app')
