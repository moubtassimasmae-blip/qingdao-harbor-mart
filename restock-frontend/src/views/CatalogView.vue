<template>
  <div class="page">
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('inv.title') }}</h3>
        <div class="card__head-tools">
          <span class="holiday-badge">🎁 Holiday Bulk</span>
          <span class="badge badge--warn">{{ t('inv.demoBadge') }}</span>
          <span class="card__count">{{ t('dash.catalog.count', inventoryList.length) }}</span>
          <button class="btn btn--primary btn--sm" type="button" @click="openProductEditor()">+ {{ t('inv.add') }}</button>
        </div>
      </div>
      <p class="inv-demo-note">{{ t('inv.demoNote') }}</p>

      <div class="inv-toolbar">
        <label class="inv-search">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <circle cx="11" cy="11" r="7" /><path d="M21 21l-4.3-4.3" />
          </svg>
          <input v-model="invQuery" class="inv-search__input" type="search" :placeholder="t('inv.search')" :aria-label="t('inv.search')" />
        </label>
        <div class="inv-filters" role="group">
          <button
            v-for="f in INV_FILTERS"
            :key="f.id"
            type="button"
            :class="['inv-filter', { 'inv-filter--active': invFilter === f.id }]"
            @click="invFilter = f.id"
          >
            {{ t(f.labelKey) }}
            <span v-if="f.id !== 'all'" class="inv-filter__count">{{ invStatusCounts[f.id] }}</span>
          </button>
        </div>
        <select v-model="invCategory" class="inv-select" :aria-label="t('inv.category')">
          <option value="">{{ t('inv.filterAll') }}</option>
          <option v-for="c in inventoryCategories" :key="c" :value="c">{{ c }}</option>
        </select>
      </div>

      <div v-if="inventoryList.length" class="product-grid">
        <article v-for="p in inventoryList" :key="p.id" class="product">
          <div class="product__media">
            <img v-if="!imgFailed[p.id]" class="product__img" :src="productImage(p)" :alt="p.productName" loading="lazy" @error="markImgFailed(p.id)" />
            <span v-else class="product__fallback">☕</span>
            <span class="product__badge">{{ p.skuCode }}</span>
            <span :class="['product__status', 'product__status--' + stockState(p)]">{{ t('inv.status' + stateCap(p)) }}</span>
          </div>
          <div class="product__body">
            <h4 class="product__name">{{ p.productName }}</h4>
            <div class="product__tags">
              <span class="tag">{{ p.category || '—' }}</span>
              <span v-if="p._local" class="tag tag--local">{{ t('inv.demoBadge') }}</span>
            </div>
            <div class="product__meta">
              <span :class="['stock', 'stock--' + stockState(p)]">{{ p.availableStock }} {{ t('dash.col.available') }}</span>
              <span class="product__price">{{ money(p.wholesalePrice) }}</span>
            </div>
            <div class="product__cost">
              <span>{{ t('inv.cost') }}</span>
              <strong>{{ money(invCost(p)) }}</strong>
            </div>
            <div class="product__actions">
              <button class="btn btn--primary btn--sm" type="button" :disabled="p._local" @click="openRestock(p)">{{ t('dash.quickRestock') }}</button>
              <button class="btn btn--ghost btn--sm" type="button" :disabled="p._local" @click="addToBatch(p)">+ {{ t('dash.batch.add') }}</button>
            </div>
            <div class="product__manage">
              <button class="btn btn--ghost btn--sm" type="button" @click="openProductEditor(p)">{{ t('inv.edit') }}</button>
              <button class="btn btn--danger btn--sm" type="button" @click="deleteProduct(p)">{{ t('inv.delete') }}</button>
            </div>
          </div>
        </article>
      </div>
      <p v-else class="muted">{{ t('dash.catalog.empty') }}</p>
    </section>

    <ProductEditorModal />
    <QuickRestockModal />
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { t } from '../store/i18n'
import catalog from '../store/catalog'
import ProductEditorModal from '../components/ProductEditorModal.vue'
import QuickRestockModal from '../components/QuickRestockModal.vue'

const {
  inventoryList,
  inventoryCategories,
  INV_FILTERS,
  invQuery,
  invFilter,
  invCategory,
  invStatusCounts,
  imgFailed,
  productImage,
  markImgFailed,
  stockState,
  stateCap,
  money,
  invCost,
  openRestock,
  addToBatch,
  openProductEditor,
  deleteProduct,
  ensureLoaded
} = catalog

onMounted(ensureLoaded)
</script>
