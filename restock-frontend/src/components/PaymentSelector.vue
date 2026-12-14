<template>
  <div class="pay" role="radiogroup" :aria-label="t('payment.title')">
    <button
      v-for="m in methods"
      :key="m.id"
      type="button"
      role="radio"
      :aria-checked="modelValue === m.id"
      :class="['pay__option', { 'pay__option--active': modelValue === m.id }]"
      @click="$emit('update:modelValue', m.id)"
    >
      <span class="pay__indicator" aria-hidden="true">
        <svg
          v-if="modelValue === m.id"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="3.2"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path d="M5 13l4 4L19 7" />
        </svg>
      </span>

      <span class="pay__logo"><PaymentLogo :id="m.id" size="md" /></span>
      <span class="pay__name">{{ t(m.labelKey) }}</span>
    </button>
  </div>
</template>

<script setup>
import { t } from '../store/i18n'
import { PAYMENT_METHODS } from '../store/payments'
import PaymentLogo from './PaymentLogo.vue'

defineProps({
  /** Currently selected payment method id. */
  modelValue: { type: String, default: '' }
})
defineEmits(['update:modelValue'])

const methods = PAYMENT_METHODS
</script>
