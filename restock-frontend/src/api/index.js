import { http, probe, anon, API_BASE } from './http'

export const authApi = {
  /** POST /api/merchant/login -> { token, tokenType, merchant } */
  login: (username, password) => http.post('/api/merchant/login', { username, password })
}

export const merchantApi = {
  getById: (id) => http.get(`/api/merchant/${id}`),
  /** PUT /api/merchant/{id}/tier?tier=GOLD -> updated MerchantDTO (SILVER / GOLD / UNLIMITED PRO) */
  updateTier: (id, tier) => http.put(`/api/merchant/${id}/tier`, null, { params: { tier } })
}

export const warehouseApi = {
  listProducts: () => http.get('/api/warehouse/products'),
  /** GET /api/warehouse/lb/port -> { service, servedByPort, warehouseNode, promoRate } */
  lbPort: () => http.get('/api/warehouse/lb/port')
}

export const aiAgentApi = {
  /**
   * POST /api/procurement/ai-agent/chat -> AiChatResponse
   * The AI Restock Advisor gathers live context from merchant/warehouse/procurement
   * and can execute real restock or cancel actions. `locale` tells the agent which
   * language to answer in; a longer timeout covers LLM mode.
   */
  chat: (merchantId, message, locale) => http.post(
    '/api/procurement/ai-agent/chat',
    { merchantId, message, locale },
    { timeout: 30000 }
  )
}

/**
 * Live payment endpoints (credit top-ups). Provider credentials stay on the
 * server; the browser only ever receives configuration status and the
 * provider's real checkout data (code_url / redirect_url).
 */
export const paymentApi = {
  /** GET /api/payment/providers -> [{ id, displayName, kind, configured, missing[] }] */
  providers: () => http.get('/api/payment/providers'),
  /** POST /api/payment/intents -> PaymentIntentVO */
  createIntent: (payload) => http.post('/api/payment/intents', payload),
  /** GET /api/payment/intents/{intentNo} -> PaymentIntentVO */
  getIntent: (intentNo) => http.get(`/api/payment/intents/${intentNo}`),
  /**
   * POST /api/payment/intents/{intentNo}/confirm with the raw callback body and
   * its X-Pay-Signature header; credit is added only after server verification.
   */
  confirm: (intentNo, rawBody, signature) => http.post(
    `/api/payment/intents/${intentNo}/confirm`,
    rawBody || '',
    {
      headers: {
        'Content-Type': 'text/plain',
        ...(signature ? { 'X-Pay-Signature': signature } : {})
      }
    }
  )
}

export const procurementApi = {
  /**
   * POST /api/procurement/restock -> RestockOrderAggregateVO
   * Sends an Idempotency-Key header so a retried request is de-duplicated
   * (no duplicate order / double stock+credit deduction).
   */
  restock: (payload, idempotencyKey) => http.post('/api/procurement/restock', payload, {
    headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : undefined
  }),
  listOrders: () => http.get('/api/procurement/orders'),
  dispatch: (id) => http.put(`/api/procurement/restock/${id}/dispatch`),
  cancel: (id) => http.put(`/api/procurement/restock/${id}/cancel`),
  degradeTest: (fail) => http.get('/api/procurement/degrade/test', { params: { fail } })
}

export { probe, anon, API_BASE }
