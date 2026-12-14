<template>
  <div v-if="showNav" class="shell">
    <Sidebar />
    <div class="workspace">
      <div class="holiday-banner" role="note">
        <span class="holiday-banner__text">🎄 HOLIDAY PEAK SEASON RESTOCK • ACTIVE PROMOTION 🎄</span>
      </div>
      <TopHeader />
      <main class="workspace__main">
        <router-view />
      </main>
    </div>
    <AiCopilot />
  </div>

  <main v-else class="app-main app-main--bare">
    <router-view />
  </main>

  <ToastHost />
</template>

<script setup>
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Sidebar from './components/Sidebar.vue'
import TopHeader from './components/TopHeader.vue'
import AiCopilot from './components/AiCopilot.vue'
import ToastHost from './components/ToastHost.vue'
import { workspace } from './store/workspace'

const route = useRoute()
const router = useRouter()
const showNav = computed(() => route.path !== '/login')

/**
 * Typing a product / SKU query from another view jumps straight to the catalog
 * page so the matching products are immediately visible.
 */
watch(
  () => workspace.search,
  (value) => {
    if (value && value.trim() && route.path !== '/catalog') {
      router.push('/catalog')
    }
  }
)
</script>
