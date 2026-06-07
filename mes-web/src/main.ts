import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './styles/global.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import { setupPermissionDirective } from './directives/permission'
import { offlineDirective } from './utils/network-status'
import { wsClient } from './utils/websocket'
import { initTheme } from './utils/theme'

// 启动时恢复主题
initTheme()

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus)
// 27: 注册离线置灰指令 v-offline
app.directive('offline', offlineDirective)

// 注册 Element Plus 图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

// 注册 v-permission 指令
setupPermissionDirective(app)

// 启动全局 WebSocket 实时推送
// 注意：必须在登录拿到 token 之后再 connect；这里仅做"如果已有 token 就连"的容错，
// 否则未登录就连接会被后端 JwtHandshakeInterceptor 拒绝，浏览器控制台一直刷 "failed"。
// 真正的连接在 userStore.login() 成功之后由 store 内调用。
try {
  if (localStorage.getItem('token')) wsClient.connect()
} catch { /* ignore */ }

app.mount('#app')