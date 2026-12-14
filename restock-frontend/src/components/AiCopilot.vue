<template>
  <div class="ai">
    <!-- Floating launcher -->
    <button
      type="button"
      :class="['ai__fab', { 'ai__fab--open': open }]"
      @click="toggle"
    >
      <span class="ai__fab-logo">AI</span>
      <span class="ai__fab-label">{{ t('ai.fab') }}</span>
    </button>

    <!-- Drawer -->
    <transition name="ai-slide">
      <section v-if="open" class="ai__panel">
        <header class="ai__head">
          <div class="ai__brand">
            <span class="ai__logo">AI</span>
            <div>
              <div class="ai__title">{{ t('ai.title') }}</div>
              <div class="ai__sub">
                {{ merchantName }} ·
                <span :class="['ai__mode', mode === 'LLM' ? 'ai__mode--llm' : 'ai__mode--fallback']">
                  {{ mode }}
                </span>
              </div>
            </div>
          </div>
          <button class="ai__close" type="button" @click="close" :aria-label="t('ai.close')">×</button>
        </header>

        <div ref="streamEl" class="ai__stream">
          <div v-if="!messages.length" class="ai__intro">
            <p>{{ t('ai.intro') }}</p>
          </div>

          <div v-for="(m, i) in messages" :key="i" :class="['ai__msg', 'ai__msg--' + m.role]">
            <div class="ai__bubble">
              <pre class="ai__text">{{ m.text }}</pre>

              <div v-if="m.trace && m.trace.length" class="ai__trace">
                <button type="button" class="ai__trace-toggle" @click="m.open = !m.open">
                  {{ t('ai.trace', m.trace.length) }} {{ m.open ? '▲' : '▼' }}
                </button>
                <div v-if="m.open" class="ai__trace-list">
                  <div v-for="(t, j) in m.trace" :key="j" class="ai__trace-item">
                    <div class="ai__trace-head">
                      <span :class="['ai__chip', t.status === 'OK' ? 'ai__chip--ok' : 'ai__chip--fail']">
                        {{ t.tool }}
                      </span>
                      <span class="ai__chip ai__chip--svc">{{ t.service }}</span>
                      <span class="ai__chip-time">{{ t.durationMs }}ms</span>
                    </div>
                    <div class="ai__trace-sum">{{ t.summary }}</div>
                    <div v-if="t.detail" class="ai__trace-detail">{{ t.detail }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div v-if="loading" class="ai__msg ai__msg--assistant">
            <div class="ai__bubble ai__bubble--typing">{{ t('ai.thinking') }}</div>
          </div>
        </div>

        <div class="ai__chips">
          <button
            v-for="c in chips"
            :key="c.text"
            type="button"
            class="ai__chip-btn"
            :disabled="loading"
            @click="send(c.text)"
          >{{ c.label }}</button>
        </div>

        <form class="ai__form" @submit.prevent="send()">
          <input
            v-model="draft"
            class="ai__input"
            type="text"
            :disabled="loading"
            :placeholder="t('ai.placeholder')"
          />
          <button class="btn btn--primary btn--sm" type="submit" :disabled="loading || !draft.trim()">{{ t('ai.send') }}</button>
        </form>
      </section>
    </transition>
  </div>
</template>

<script setup>
import { computed, nextTick, reactive, ref } from 'vue'
import { aiAgentApi } from '../api'
import { session } from '../store/session'
import { toast } from '../store/toast'
import { bumpAgentRefresh } from '../store/agentRefresh'
import { locale, t } from '../store/i18n'

const open = ref(false)
const draft = ref('')
const loading = ref(false)
const mode = ref('FALLBACK')
const streamEl = ref(null)
const messages = reactive([])

/**
 * Quick-prompt chips: the label is localised, while the canonical English text is
 * what actually gets sent (the backend answers in `locale` either way).
 */
const chips = computed(() => [
  { label: t('ai.chip.recommend'), text: 'Recommend optimal restock' },
  { label: t('ai.chip.quote'), text: 'Quote 10 cartons of SKU-1001' },
  { label: t('ai.chip.order'), text: 'Order 6 cartons of SKU-1001' },
  { label: t('ai.chip.summary'), text: 'Summarize recent orders' }
])

const merchantName = computed(
  () => session.merchant?.storeName || session.merchant?.username || t('ai.yourStore')
)

function toggle() {
  open.value = !open.value
  if (open.value) scrollDown()
}
function close() {
  open.value = false
}

async function scrollDown() {
  await nextTick()
  if (streamEl.value) streamEl.value.scrollTop = streamEl.value.scrollHeight
}

async function send(text) {
  const message = (text ?? draft.value).trim()
  if (!message || loading.value) return
  const merchantId = session.merchant?.id
  if (!merchantId) {
    toast.warn(t('ai.needSignIn'))
    return
  }

  messages.push({ role: 'user', text: message })
  draft.value = ''
  loading.value = true
  scrollDown()

  try {
    const res = await aiAgentApi.chat(merchantId, message, locale.value)
    mode.value = res.mode || 'FALLBACK'
    messages.push({
      role: 'assistant',
      text: res.reply,
      trace: res.toolTrace || [],
      open: false
    })
    if (res.mutated) {
      bumpAgentRefresh(res.action)
      if (res.action === 'CREATE_ORDER') {
        toast.success(res.duplicate
          ? t('ai.orderDup', res.orderNo)
          : t('ai.orderCreated', res.orderNo))
      } else if (res.action === 'CANCEL_ORDER') {
        toast.success(t('ai.orderCancelled', res.orderNo))
      }
    }
  } catch (e) {
    /* http layer already surfaced the error (401/429/503/400) */
  } finally {
    loading.value = false
    scrollDown()
  }
}
</script>
