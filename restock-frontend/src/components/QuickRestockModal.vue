<template>
  <div v-if="activeProduct" class="modal" @click.self="closeRestock">
    <div class="modal__panel">
      <div class="modal__head">
        <h3>{{ t('dash.modal.title') }}</h3>
        <button class="modal__close" type="button" @click="closeRestock">×</button>
      </div>

      <div class="modal__body">
        <div class="summary-row">
          <span>{{ t('dash.modal.product') }}</span>
          <strong>{{ activeProduct.productName }}</strong>
        </div>
        <div class="summary-row">
          <span>{{ t('dash.modal.sku') }}</span>
          <strong><code>{{ activeProduct.skuCode }}</code></strong>
        </div>
        <div class="summary-row">
          <span>{{ t('dash.modal.wholesalePrice') }}</span>
          <strong>{{ money(activeProduct.wholesalePrice) }}</strong>
        </div>
        <div class="summary-row">
          <span>{{ t('dash.modal.minOrderQty') }}</span>
          <strong>{{ activeProduct.minOrderQty }}</strong>
        </div>
        <div class="summary-row">
          <span>{{ t('dash.modal.availableStock') }}</span>
          <strong>{{ activeProduct.availableStock }}</strong>
        </div>

        <label class="field" style="margin-top: 14px;">
          <span class="field__label">{{ t('dash.modal.quantity') }}</span>
          <input v-model.number="quantity" class="field__input" type="number" :min="1" />
        </label>

        <p class="modal__preview">
          {{ t('dash.modal.estimated', money(estimatedUnitPrice)) }}
        </p>

        <div class="field" style="margin-top: 14px;">
          <span class="field__label">{{ t('payment.title') }}</span>
          <PaymentSelector v-model="restockMethod" />
        </div>
        <p v-if="restockMessage" :class="['payment-status', 'payment-status--' + restockMessage.tone]">{{ restockMessage.text }}</p>

        <div v-if="restockResult" class="result">
          <div class="result__head">{{ t('dash.modal.orderCreated') }}</div>
          <div class="summary-row"><span>{{ t('dash.modal.orderNo') }}</span><strong>{{ restockResult.orderNo }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.modal.status') }}</span><strong>{{ restockResult.orderStatus }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.modal.quantity') }}</span><strong>{{ restockResult.quantity }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.modal.total') }}</span><strong>{{ money(restockResult.totalAmount) }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.modal.node') }}</span><strong>{{ restockResult.warehouseNode ?? '—' }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.modal.created') }}</span><strong>{{ formatTime(restockResult.createdAt) }}</strong></div>
        </div>
      </div>

      <div class="modal__foot">
        <button class="btn btn--ghost" type="button" @click="closeRestock">{{ t('dash.modal.close') }}</button>
        <button class="btn btn--primary" type="button" :disabled="submitting" @click="submitRestock">
          {{ submitting ? t('dash.modal.submitting') : t('dash.modal.submit') }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { t } from '../store/i18n'
import catalog from '../store/catalog'
import PaymentSelector from './PaymentSelector.vue'

const { activeProduct, quantity, submitting, restockResult, restockMethod, restockMessage, estimatedUnitPrice, closeRestock, submitRestock, money, formatTime } = catalog
</script>
