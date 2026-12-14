import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './store/i18n'
import './styles.css'

createApp(App).use(router).mount('#app')
