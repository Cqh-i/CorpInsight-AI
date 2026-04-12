import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import './assets/styles/global.scss'
import App from './App.vue'
import store from './store'

const app = createApp(App)
app.use(ElementPlus)
app.use(store)
app.mount('#app')

store.dispatch('initTheme')
