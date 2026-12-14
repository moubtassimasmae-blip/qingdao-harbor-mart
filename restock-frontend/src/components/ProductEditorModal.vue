<template>
  <div v-if="productEditor.open" class="modal" @click.self="closeProductEditor">
    <div class="modal__panel">
      <div class="modal__head">
        <h3>{{ productEditor.id ? t('inv.editTitle') : t('inv.addTitle') }}</h3>
        <button class="modal__close" type="button" @click="closeProductEditor">×</button>
      </div>

      <div class="modal__body">
        <p class="inv-demo-note" style="margin-top: -4px;">{{ t('inv.demoNote') }}</p>
        <p v-if="productEditor.error" class="payment-status payment-status--danger">{{ t('inv.required') }}</p>

        <label class="field">
          <span class="field__label">{{ t('dash.modal.product') }} *</span>
          <input v-model.trim="productEditor.form.productName" class="field__input" type="text" />
        </label>
        <label class="field">
          <span class="field__label">{{ t('dash.modal.sku') }} *</span>
          <input v-model.trim="productEditor.form.skuCode" class="field__input" type="text" />
        </label>
        <label class="field">
          <span class="field__label">{{ t('inv.category') }}</span>
          <input v-model.trim="productEditor.form.category" class="field__input" type="text" />
        </label>
        <label class="field">
          <span class="field__label">{{ t('inv.cost') }}</span>
          <input v-model.number="productEditor.form.cost" class="field__input" type="number" min="0" step="0.01" />
        </label>
        <label class="field">
          <span class="field__label">{{ t('dash.modal.wholesalePrice') }} *</span>
          <input v-model.number="productEditor.form.wholesalePrice" class="field__input" type="number" min="0" step="0.01" />
        </label>
        <label class="field">
          <span class="field__label">{{ t('dash.modal.quantity') }} *</span>
          <input v-model.number="productEditor.form.availableStock" class="field__input" type="number" min="0" />
        </label>
      </div>

      <div class="modal__foot">
        <button class="btn btn--ghost" type="button" @click="closeProductEditor">{{ t('inv.cancel') }}</button>
        <button class="btn btn--primary" type="button" @click="saveProduct">{{ t('inv.save') }}</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { t } from '../store/i18n'
import catalog from '../store/catalog'

const { productEditor, closeProductEditor, saveProduct } = catalog
</script>
