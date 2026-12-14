<template>
  <div class="paypanel">
    <!-- No method selected yet -->
    <template v-if="!methodDef">
      <button class="btn btn--topup" type="button" disabled>
        {{ t('billing.topupAction', amountLabel) }}
      </button>
      <p class="paypanel__hint">{{ t('payment.none') }}</p>
    </template>

    <template v-else>
      <!-- ---------- Payment summary ---------- -->
      <div class="paysummary" role="group" :aria-label="t('pay.summary')">
        <div class="paysummary__head">
          <span class="paysummary__title">{{ t('pay.summary') }}</span>
          <span class="paysummary__head-right">
            <span
              :class="['paysummary__mode', liveReady ? 'paysummary__mode--live' : 'paysummary__mode--demo']"
            >
              {{ liveReady ? t('payment.configured') : t('pay.sandbox') }}
            </span>
            <PaymentLogo :id="method" size="sm" />
          </span>
        </div>
        <div class="paysummary__row">
          <span class="paysummary__k">{{ t('pay.account') }}</span>
          <span class="paysummary__v">{{ accountLabel }}</span>
        </div>
        <div class="paysummary__row">
          <span class="paysummary__k">{{ t('pay.transactionId') }}</span>
          <code class="paysummary__id">{{ intentNo || '—' }}</code>
        </div>
        <div class="paysummary__row">
          <span class="paysummary__k">{{ t('pay.amount') }}</span>
          <span class="paysummary__v">{{ amountLabel }}</span>
        </div>
        <div class="paysummary__row">
          <span class="paysummary__k">{{ t('pay.serviceFee') }}</span>
          <span class="paysummary__v">{{ money(fee) }}</span>
        </div>
        <div class="paysummary__row paysummary__row--total">
          <span>{{ t('pay.totalPayable') }}</span>
          <strong>{{ money(total) }}</strong>
        </div>
      </div>

      <!-- ---------- Card details form (Visa) ---------- -->
      <div v-if="kind === 'card'" class="cardform">
        <label class="field">
          <span class="field__label">{{ t('payment.card.holder') }}</span>
          <input
            v-model.trim="card.holderName"
            class="field__input"
            type="text"
            autocomplete="cc-name"
            :placeholder="t('payment.card.holderPlaceholder')"
          />
        </label>
        <label class="field">
          <span class="field__label">{{ t('payment.card.number') }}</span>
          <input
            v-model="card.number"
            class="field__input"
            type="text"
            inputmode="numeric"
            autocomplete="cc-number"
            placeholder="1234 5678 9012 3456"
            @input="onNumber"
          />
        </label>
        <div class="cardform__row">
          <label class="field">
            <span class="field__label">{{ t('payment.card.expiry') }}</span>
            <input
              v-model="card.expiry"
              class="field__input"
              type="text"
              inputmode="numeric"
              maxlength="5"
              autocomplete="cc-exp"
              placeholder="MM/YY"
              @input="onExpiry"
            />
          </label>
          <label class="field">
            <span class="field__label">{{ t('payment.card.cvc') }}</span>
            <input
              v-model="card.cvc"
              class="field__input"
              type="text"
              inputmode="numeric"
              maxlength="4"
              autocomplete="cc-csc"
              placeholder="CVC"
              @input="onCvc"
            />
          </label>
        </div>
      </div>

      <!-- ---------- Redirect notice (PayPal / UnionPay) ---------- -->
      <div v-else-if="kind === 'redirect'" class="payment-status payment-status--info">
        {{ t('payment.redirect.hint') }}
      </div>

      <!-- ---------- Result banners ---------- -->
      <div v-if="phase === 'success'" class="payment-status payment-status--ok">
        <div class="payment-status__row">
          <strong>{{ t('pay.successTitle') }}</strong>
          <span class="badge badge--ok">{{ t('payment.status.paid') }}</span>
        </div>
        <p class="payment-status__note">{{ t('payment.paid', providerName, resultRef) }}</p>
        <button class="btn btn--ghost btn--sm" type="button" @click="onReceipt">
          {{ t('pay.downloadReceipt') }}
        </button>
      </div>
      <div v-else-if="phase === 'failed' && error" class="payment-status payment-status--danger">
        <div class="payment-status__row">
          <strong>{{ t('pay.failTitle') }}</strong>
          <span class="badge badge--danger">{{ t('payment.status.failed') }}</span>
        </div>
        <p class="payment-status__note">{{ error }}</p>
      </div>

      <!-- ---------- QR checkout (Alipay / WeChat Pay) ---------- -->
      <div v-if="kind === 'qrcode'" class="qrcheckout">
        <div class="qrcheckout__head">
          <span class="qrcheckout__title">{{ t('pay.scanTitle') }}</span>
          <span :class="['badge', statusBadge]">{{ statusText }}</span>
        </div>

        <div class="qr-frame">
          <img
            v-if="showStatic"
            :src="staticSrc"
            class="qr-frame__img"
            :alt="t('pay.scanTitle')"
            @error="qrImgError = true"
          />
          <canvas v-else-if="useCanvas" ref="qrCanvas" class="qr-frame__canvas"></canvas>
          <div v-else class="qr-frame__fallback">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.4" aria-hidden="true">
              <rect x="3" y="3" width="7" height="7" rx="1.4" />
              <rect x="14" y="3" width="7" height="7" rx="1.4" />
              <rect x="3" y="14" width="7" height="7" rx="1.4" />
              <path d="M14 14h3v3h-3zM20 14v3M14 20h7" />
            </svg>
            <span class="qr-frame__fallback-title">{{ t('pay.qrMissingTitle') }}</span>
            <span v-if="staticSrc" class="qr-frame__fallback-path">
              {{ t('pay.qrMissingHint') }}
              <code>{{ staticSrc }}</code>
            </span>
            <span v-else>{{ t('pay.fallbackQr') }}</span>
          </div>
          <span class="qr-frame__scan" aria-hidden="true"></span>
        </div>

        <p class="paypanel__hint">{{ t('pay.scanHint', providerName) }}</p>

        <div v-if="isSandbox" class="payment-status payment-status--warn">
          <strong>{{ t('pay.sandbox') }}</strong>
          <p class="payment-status__note">{{ t('pay.sandboxNote') }}</p>
        </div>
      </div>

      <!-- Sandbox notice for card / redirect methods -->
      <div v-else-if="isSandbox" class="payment-status payment-status--warn">
        <strong>{{ t('pay.sandbox') }}</strong>
        <p class="payment-status__note">{{ t('pay.sandboxNote') }}</p>
      </div>

      <!-- ---------- Actions ---------- -->
      <div class="paypanel__actions">
        <button
          v-if="phase !== 'success'"
          class="btn btn--topup"
          type="button"
          :disabled="phase === 'processing'"
          @click="start"
        >
          <span v-if="phase === 'processing'" class="spinner" aria-hidden="true"></span>
          {{ phase === 'processing' ? t('pay.processing') : t('pay.confirmPay') }}
        </button>

        <button
          v-else
          class="btn btn--topup"
          type="button"
          @click="reset"
        >
          {{ t('pay.another') }}
        </button>

        <button
          v-if="showCheck"
          class="btn btn--ghost btn--block"
          type="button"
          :disabled="phase === 'processing'"
          @click="checkStatus"
        >
          {{ t('payment.status.check') }}
        </button>

        <button
          v-if="isSandbox && phase !== 'success'"
          class="btn btn--ghost btn--block"
          type="button"
          @click="demoConfirm"
        >
          {{ t('pay.simulate') }}
        </button>

        <button
          v-if="intentNo"
          class="btn btn--ghost btn--block"
          type="button"
          @click="reset"
        >
          {{ t('pay.cancel') }}
        </button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import QRCode from 'qrcode'
import { t } from '../store/i18n'
import { toast } from '../store/toast'
import {
  createPaymentIntent,
  getPaymentIntent,
  getPaymentMethod,
  loadProviderStatus,
  paymentMethodStatus,
  staticQrPath,
  serviceFee,
  totalPayable,
  downloadReceipt,
  PaymentError
} from '../store/payments'
import PaymentLogo from './PaymentLogo.vue'

const props = defineProps({
  /** Selected payment method id ('' when none). */
  method: { type: String, default: '' },
  /** Amount in currency units, sent to the provider. */
  amount: { type: Number, required: true },
  /** Pre-formatted USD label, e.g. "$500.00". */
  amountLabel: { type: String, required: true },
  /** ISO currency code. */
  currency: { type: String, default: 'USD' },
  /** Merchant whose credit is topped up. */
  merchantId: { type: [Number, String], default: null },
  /** Human-readable account label shown in the summary. */
  account: { type: String, default: '' },
  /** Optional reference echoed back by the provider. */
  reference: { type: String, default: '' }
})
const emit = defineEmits(['completed', 'demo-completed'])

const methodDef = computed(() => getPaymentMethod(props.method))
const kind = computed(() => methodDef.value?.kind || '')
const providerName = computed(() => (methodDef.value ? t(methodDef.value.labelKey) : ''))
const accountLabel = computed(() => props.account || (props.merchantId ? '#' + props.merchantId : '—'))

/* ------------------------------------------------------------------ state */
/** idle → processing → awaiting → success | failed */
const phase = ref('idle')
const intent = ref(null)
const error = ref(null)
const resultRef = ref('')
const demoMode = ref(false)
const qrCanvas = ref(null)
const qrImgError = ref(false)

const card = reactive({ holderName: '', number: '', expiry: '', cvc: '' })

const fee = computed(() => serviceFee(props.amount))
const total = computed(() => totalPayable(props.amount))
const intentNo = computed(() => intent.value?.intentNo || '')
const isSandbox = computed(() => demoMode.value || !!intent.value?.message?.includes('SANDBOX'))

/* Live gateway readiness for the selected method (drives the summary mode chip). */
const liveReady = computed(() => !!paymentMethodStatus(props.method)?.configured)

/* QR display: prefer the provider QR, then the merchant's static image, then a graphic. */
const staticSrc = computed(() => staticQrPath(props.method))
const hasStatic = computed(() => !!staticSrc.value && !qrImgError.value)
const hasProviderQr = computed(() => !!intent.value?.codeUrl)
const showStatic = computed(() => hasStatic.value && !hasProviderQr.value)
const useCanvas = computed(() => hasProviderQr.value && !showStatic.value)

const showCheck = computed(() => phase.value === 'awaiting' && !!intentNo.value && !demoMode.value)
const statusText = computed(() => {
  if (phase.value === 'success') return t('payment.status.paid')
  if (phase.value === 'failed') return t('payment.status.failed')
  return t('payment.status.pending')
})
const statusBadge = computed(() =>
  phase.value === 'success' ? 'badge--ok' : phase.value === 'failed' ? 'badge--danger' : 'badge--warn'
)

function money(value) {
  const n = Number(value) || 0
  return '$' + n.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function demoIntentNo() {
  return 'DEMO-' + Date.now().toString(36).toUpperCase()
}

/* -------------------------------------------------------- input formatting */
function digitsOnly(value) {
  return String(value || '').replace(/\D/g, '')
}
function onNumber() {
  card.number = digitsOnly(card.number).replace(/(\d{4})(?=\d)/g, '$1 ').slice(0, 23)
}
function onExpiry() {
  const d = digitsOnly(card.expiry).slice(0, 4)
  card.expiry = d.length >= 3 ? `${d.slice(0, 2)}/${d.slice(2)}` : d
}
function onCvc() {
  card.cvc = digitsOnly(card.cvc).slice(0, 4)
}

/* --------------------------------------------------------------- validation */
function validateCard() {
  if (!card.holderName) return t('payment.card.required')
  const number = digitsOnly(card.number)
  if (number.length < 12 || number.length > 19) return t('payment.card.invalidNumber')
  if (!/^(0[1-9]|1[0-2])\/\d{2}$/.test(card.expiry)) return t('payment.card.invalidExpiry')
  if (!/^\d{3,4}$/.test(card.cvc)) return t('payment.card.invalidCvc')
  return null
}

/* ------------------------------------------------------------------ actions */
function reset() {
  stopPolling()
  phase.value = 'idle'
  intent.value = null
  error.value = null
  resultRef.value = ''
  demoMode.value = false
  qrImgError.value = false
  card.holderName = ''
  card.number = ''
  card.expiry = ''
  card.cvc = ''
}

async function start() {
  if (!methodDef.value || phase.value === 'processing') return
  error.value = null
  qrImgError.value = false

  let cardPayload = null
  if (kind.value === 'card') {
    const problem = validateCard()
    if (problem) {
      error.value = problem
      phase.value = 'failed'
      return
    }
    cardPayload = {
      holderName: card.holderName,
      number: digitsOnly(card.number),
      expiry: card.expiry,
      cvc: card.cvc
    }
  }

  phase.value = 'processing'
  try {
    const res = await createPaymentIntent({
      methodId: props.method,
      amount: props.amount,
      currency: props.currency,
      reference: props.reference || `TOPUP-${Date.now()}`,
      merchantId: props.merchantId,
      card: cardPayload
    })
    intent.value = res
    applyIntent(res)
  } catch (e) {
    if (e instanceof PaymentError && e.code === 'CREDENTIALS_REQUIRED') {
      // Provider not configured → clearly-labelled sandbox/demo checkout.
      demoMode.value = true
      intent.value = {
        intentNo: demoIntentNo(),
        status: 'PENDING',
        provider: props.method,
        amount: props.amount,
        message: 'SANDBOX'
      }
      phase.value = 'awaiting'
      toast.warn(t('pay.sandboxToast', providerName.value))
    } else {
      error.value =
        e instanceof PaymentError ? e.message : e?.message || t('payment.failed', providerName.value, '')
      phase.value = 'failed'
      toast.error(error.value)
    }
  }
}

function applyIntent(res) {
  if (res.status === 'PAID') {
    onPaid(res)
  } else if (res.status === 'FAILED') {
    stopPolling()
    error.value = res.message || t('payment.status.failed')
    phase.value = 'failed'
  } else {
    phase.value = 'awaiting'
    if (res.redirectUrl && kind.value === 'redirect') openRedirect()
    if (res.codeUrl && kind.value === 'qrcode') nextTick(() => renderQr(res.codeUrl))
    startPolling()
  }
}

function openRedirect() {
  const url = intent.value?.redirectUrl
  if (url) window.open(url, '_blank', 'noopener')
}

async function renderQr(url) {
  await nextTick()
  if (!qrCanvas.value) return
  try {
    await QRCode.toCanvas(qrCanvas.value, url, {
      width: 208,
      margin: 1,
      color: { dark: '#422719', light: '#F8F0E5' }
    })
  } catch (e) {
    /* keep the static / fallback graphic if canvas rendering fails */
  }
}

async function checkStatus() {
  if (!intentNo.value) return
  const previous = phase.value
  phase.value = 'processing'
  try {
    const res = await getPaymentIntent(intentNo.value)
    intent.value = res
    applyIntent(res)
  } catch (e) {
    phase.value = previous
    toast.error(t('payment.status.checkFailed'))
  }
}

function onPaid(res) {
  stopPolling()
  phase.value = 'success'
  resultRef.value = res.providerRef || res.intentNo || ''
  toast.success(t('payment.paid', providerName.value, resultRef.value))
  emit('completed', res)
}

/** Record a clearly-labelled sandbox/demo confirmation (never touches the live balance). */
function demoConfirm() {
  stopPolling()
  const tx = {
    intentNo: intent.value?.intentNo || demoIntentNo(),
    provider: props.method,
    amount: props.amount,
    currency: props.currency,
    fee: fee.value,
    total: total.value,
    status: 'PAID',
    reference: props.reference,
    demo: true,
    createdAt: new Date().toISOString()
  }
  phase.value = 'success'
  resultRef.value = tx.intentNo
  emit('demo-completed', tx)
  toast.info(t('pay.demoRecorded'))
}

function onReceipt() {
  const tx = {
    intentNo: resultRef.value || intentNo.value,
    provider: props.method,
    amount: props.amount,
    currency: props.currency,
    fee: fee.value,
    total: total.value,
    reference: props.reference,
    demo: isSandbox.value,
    createdAt: new Date().toISOString()
  }
  if (!downloadReceipt(tx)) toast.error(t('payment.status.checkFailed'))
}

/* ----------------------------------------------------- status polling */
let timer = null
function startPolling() {
  stopPolling()
  timer = setInterval(async () => {
    if (!intent.value?.intentNo || demoMode.value) return stopPolling()
    try {
      const res = await getPaymentIntent(intent.value.intentNo)
      intent.value = res
      if (res.status === 'PAID') {
        onPaid(res)
      } else if (res.status === 'FAILED') {
        stopPolling()
        error.value = res.message || t('payment.status.failed')
        phase.value = 'failed'
      }
    } catch (e) {
      /* transient poll failure - keep trying until the intent settles */
    }
  }, 5000)
}
function stopPolling() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

watch(() => [props.method, props.amount], () => reset())
onMounted(() => loadProviderStatus())
onUnmounted(stopPolling)
</script>
