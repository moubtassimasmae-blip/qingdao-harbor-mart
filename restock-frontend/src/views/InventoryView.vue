<template>
  <div class="page">
    <RestockAlertsCard />
    <QuickRestockModal />
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import catalog from '../store/catalog'
import RestockAlertsCard from '../components/RestockAlertsCard.vue'
import QuickRestockModal from '../components/QuickRestockModal.vue'

const { ensureLoaded } = catalog
onMounted(ensureLoaded)
</script>
