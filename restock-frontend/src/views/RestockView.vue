<template>
  <div class="page">
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('dash.batch.title') }}</h3>
        <button v-if="batch.length" class="btn btn--ghost btn--sm" type="button" @click="clearBatch">{{ t('dash.batch.clear') }}</button>
      </div>

      <div v-if="batch.length" class="batch">
        <div class="batch__list">
          <div v-for="item in batch" :key="item.id" class="batch-row">
            <div class="batch-row__info">
              <div class="batch-row__name">{{ item.productName }}</div>
              <div class="batch-row__sku"><code>{{ item.skuCode }}</code></div>
            </div>
            <div class="batch-row__qty">
              <button class="qty-btn" type="button" @click="bumpQty(item, -1)">−</button>
              <input v-model.number="item.quantity" class="batch-row__input" type="number" min="1" />
              <button class="qty-btn" type="button" @click="bumpQty(item, 1)">+</button>
            </div>
            <span class="batch-row__sum">{{ money(batchLine(item)) }}</span>
            <button class="batch-row__remove" type="button" :aria-label="t('dash.batch.remove')" @click="removeFromBatch(item.id)">×</button>
          </div>
        </div>

        <div class="batch__summary">
          <div class="summary-row"><span>{{ t('dash.batch.subtotal') }}</span><strong>{{ money(batchSubtotal) }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.batch.tier', tierDiscount.toFixed(2)) }}</span><strong>{{ money(batchTierTotal) }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.batch.promo', promoFactor.toFixed(2)) }}</span><strong>{{ promoOff }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.batch.total') }}</span><strong class="batch__total">{{ money(batchTotal) }}</strong></div>
          <div class="field" style="margin-top: 10px;">
            <span class="field__label">{{ t('payment.title') }}</span>
            <PaymentSelector v-model="batchMethod" />
          </div>
          <p v-if="batchMessage" :class="['payment-status', 'payment-status--' + batchMessage.tone]">{{ batchMessage.text }}</p>
          <div style="display:flex; justify-content:flex-end; gap:10px; margin-top:4px;">
            <button class="btn btn--primary" type="button" :disabled="batchSubmitting" @click="submitBatch">
              {{ batchSubmitting ? t('dash.batch.submitting') : t('dash.batch.submit') }}
            </button>
          </div>
        </div>
      </div>
      <p v-else class="batch__empty">{{ t('dash.batch.empty') }}</p>
    </section>

    <QuickRestockModal />
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { t } from '../store/i18n'
import catalog from '../store/catalog'
import PaymentSelector from '../components/PaymentSelector.vue'
import QuickRestockModal from '../components/QuickRestockModal.vue'

const {
  batch,
  clearBatch,
  bumpQty,
  money,
  batchLine,
  removeFromBatch,
  batchSubtotal,
  batchTierTotal,
  batchTotal,
  tierDiscount,
  promoFactor,
  promoOff,
  batchMethod,
  batchMessage,
  batchSubmitting,
  submitBatch,
  ensureLoaded
} = catalog

onMounted(ensureLoaded)
</script>
