<template>
  <div class="toast-host">
    <transition-group name="toast">
      <div
        v-for="t in toasts"
        :key="t.id"
        :class="['toast', 'toast--' + t.type]"
        @click="remove(t.id)"
      >
        <span class="toast__icon">{{ icon(t.type) }}</span>
        <span class="toast__message">{{ t.message }}</span>
      </div>
    </transition-group>
  </div>
</template>

<script setup>
import { toasts, remove } from '../store/toast'

function icon(type) {
  switch (type) {
    case 'success': return '✓'
    case 'warn': return '!'
    case 'error': return '×'
    default: return 'i'
  }
}
</script>
