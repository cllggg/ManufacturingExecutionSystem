import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './styles/global.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import { setupPermissionDirective } from './directives/permission'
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
wsClient.connect()

app.mount('#app')