import axios from 'axios'
import { session } from '../store/session'
import { toast } from '../store/toast'
import { t } from '../store/i18n'

/** All traffic goes through the api-gateway (:7000). */
export const API_BASE = 'http://localhost:7000'

function attachToken(config) {
  const token = session.getToken()
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
}

/**
 * Map a business / HTTP code to a user-facing notice.
 *  - 401 -> clear the session and bounce back to the login screen
 *  - 429 -> Sentinel QPS throttling (blockHandler)
 *  - 503 -> Sentinel degradation / fallback
 */
function notify(code, message) {
  const msg = message || t('err.failed')
  if (code === 401) {
    session.clear()
    toast.error(t('err.401', msg))
    // Lazy import avoids a circular dependency between the api layer and the router.
    import('../router').then(({ default: router }) => {
      if (router.currentRoute.value.path !== '/login') router.push('/login')
    })
  } else if (code === 429) {
    toast.warn(t('err.429', msg))
  } else if (code === 503) {
    toast.warn(t('err.503', msg))
  } else {
    toast.error(msg)
  }
}

/**
 * Main client: attaches the bearer token and unwraps the unified {@code Result<T>}.
 * Callers receive {@code result.data} directly on success.
 */
export const http = axios.create({ baseURL: API_BASE, timeout: 15000 })
http.interceptors.request.use(attachToken)
http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) return body.data
      notify(body.code, body.msg)
      return Promise.reject(Object.assign(new Error(body.msg || 'Request failed'), { code: body.code }))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const body = error.response?.data
    if (error.response) {
      // The gateway answered but with an error payload (4xx/5xx).
      notify(status, (body && body.msg) || error.message || t('err.failed'))
    } else if (error.code === 'ECONNABORTED') {
      // No response within the axios timeout window.
      toast.error(t('err.timeout', API_BASE))
    } else {
      // No response at all: the backend is down or the gateway is unreachable.
      toast.error(t('err.network', API_BASE))
    }
    return Promise.reject(error)
  }
)

/**
 * Auth-attached probe: keeps the full axios response (HTTP status + Result body)
 * and never rejects, so the governance demo panel can tally 200/429/503 itself.
 */
export const probe = axios.create({
  baseURL: API_BASE,
  timeout: 15000,
  validateStatus: () => true
})
probe.interceptors.request.use(attachToken)

/**
 * Anonymous probe: deliberately sends NO Authorization header so the gateway's
 * 401 handling can be demonstrated from the browser.
 */
export const anon = axios.create({
  baseURL: API_BASE,
  timeout: 15000,
  validateStatus: () => true
})
