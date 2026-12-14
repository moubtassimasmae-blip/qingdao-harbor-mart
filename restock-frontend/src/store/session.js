import { reactive } from 'vue'

const TOKEN_KEY = 'restock.token'
const MERCHANT_KEY = 'restock.merchant'

function readMerchant() {
  try {
    return JSON.parse(localStorage.getItem(MERCHANT_KEY) || 'null')
  } catch (e) {
    return null
  }
}

/**
 * Tiny reactive session store. Persists the JWT + merchant profile to
 * localStorage so a refresh keeps the owner logged in.
 */
export const session = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  merchant: readMerchant(),

  getToken() {
    return this.token
  },
  isAuthenticated() {
    return !!this.token
  },
  setAuth(token, merchant) {
    this.token = token || ''
    this.merchant = merchant || null
    if (token) localStorage.setItem(TOKEN_KEY, token)
    if (merchant) localStorage.setItem(MERCHANT_KEY, JSON.stringify(merchant))
  },
  setMerchant(merchant) {
    this.merchant = merchant || null
    if (merchant) localStorage.setItem(MERCHANT_KEY, JSON.stringify(merchant))
  },
  clear() {
    this.token = ''
    this.merchant = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(MERCHANT_KEY)
  }
})
