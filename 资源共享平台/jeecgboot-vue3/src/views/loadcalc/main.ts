// 此文件在独立应用模式下作为入口，嵌入 JeecgBoot 后不再直接挂载 Vue 实例
// Pinia 由 JeecgBoot 主应用在 main.ts 中统一注册，此处不再重复创建
// 保留 store 导出供模块内部使用

// import { createApp } from 'vue'
// import { createPinia } from 'pinia'
// import App from './App.vue'
// import { router } from './router'
// import { i18n } from './i18n'
// import './styles/global.scss'

// const app = createApp(App)
// app.use(createPinia())
// app.use(router)
// app.use(i18n)
// app.mount('#app')
