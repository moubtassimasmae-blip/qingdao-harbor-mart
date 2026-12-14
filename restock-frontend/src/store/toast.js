import { reactive } from 'vue'

let seq = 0

/** Global toast queue rendered by <ToastHost/>. */
export const toasts = reactive([])

function push(type, message, timeout) {
  const id = ++seq
  toasts.push({ id, type, message })
  if (timeout) setTimeout(() => remove(id), timeout)
  return id
}

export function remove(id) {
  const index = toasts.findIndex((t) => t.id === id)
  if (index !== -1) toasts.splice(index, 1)
}

export const toast = {
  success: (message) => push('success', message, 4000),
  info: (message) => push('info', message, 4500),
  warn: (message) => push('warn', message, 7000),
  error: (message) => push('error', message, 7000)
}
