<template>
  <label class="locale-switch" :title="t('locale.label')">
    <svg class="locale-switch__globe" viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.6" />
      <path d="M3 12h18M12 3c2.5 3 2.5 15 0 18M12 3c-2.5 3-2.5 15 0 18" fill="none" stroke="currentColor" stroke-width="1.6" />
    </svg>
    <select
      class="locale-switch__select"
      :value="locale"
      :aria-label="t('locale.label')"
      @change="onChange"
    >
      <option v-for="code in locales" :key="code" :value="code">{{ localeName(code) }}</option>
    </select>
  </label>
</template>

<script setup>
import { locale, SUPPORTED as locales, localeName, setLocale, t } from '../store/i18n'

function onChange(event) {
  setLocale(event.target.value)
}
</script>
