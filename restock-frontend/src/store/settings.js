import { reactive, watch } from 'vue'

/**
 * User preferences store, persisted to localStorage so the dashboard keeps the
 * owner's choices (low-stock threshold, table density, notification badge)
 * across refreshes. Only UI preferences live here — no merchant/backend data.
 */
const KEY = 'restock.settings'

/** Allowed low-stock thresholds (units). */
export const THRESHOLDS = [10, 20, 50]

/** Factory defaults, also used by the "reset preferences" action. */
export const DEFAULTS = {
  lowStockThreshold: 50,
  density: 'comfortable',
  notifBadge: true
}

function load() {
  try {
    const raw = JSON.parse(localStorage.getItem(KEY) || '{}')
    return {
      lowStockThreshold: THRESHOLDS.includes(Number(raw.lowStockThreshold))
        ? Number(raw.lowStockThreshold)
        : DEFAULTS.lowStockThreshold,
      density: raw.density === 'compact' ? 'compact' : 'comfortable',
      notifBadge: raw.notifBadge === undefined ? DEFAULTS.notifBadge : !!raw.notifBadge
    }
  } catch (e) {
    return { ...DEFAULTS }
  }
}

export const settings = reactive(load())

/** Reflect the density choice on <html> so the CSS can react globally. */
function applyDensity() {
  if (typeof document !== 'undefined') {
    document.documentElement.setAttribute('data-density', settings.density)
  }
}

function persist() {
  try {
    localStorage.setItem(
      KEY,
      JSON.stringify({
        lowStockThreshold: settings.lowStockThreshold,
        density: settings.density,
        notifBadge: settings.notifBadge
      })
    )
  } catch (e) {
    /* storage may be unavailable — preferences simply won't persist */
  }
}

applyDensity()
watch(() => [settings.lowStockThreshold, settings.density, settings.notifBadge], () => {
  applyDensity()
  persist()
})

export function setThreshold(value) {
  const n = Number(value)
  settings.lowStockThreshold = THRESHOLDS.includes(n) ? n : DEFAULTS.lowStockThreshold
}

export function setDensity(value) {
  settings.density = value === 'compact' ? 'compact' : 'comfortable'
}

export function setNotifBadge(value) {
  settings.notifBadge = !!value
}

export function resetSettings() {
  Object.assign(settings, DEFAULTS)
}
