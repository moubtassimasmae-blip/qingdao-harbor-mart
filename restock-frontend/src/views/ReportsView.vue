<template>
  <div class="page">
    <SalesChartCard />

    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('reports.analytics') }}</h3>
        <div class="card__head-tools">
          <span class="card__count">{{ t('reports.analyticsHint') }}</span>
          <button class="btn btn--ghost btn--sm" type="button" @click="downloadAnalytics">{{ t('reports.download') }}</button>
        </div>
      </div>

      <div class="rep-grid">
        <article class="rep">
          <div class="rep__head">
            <h4 class="rep__title">{{ t('rep.bestSellers') }}</h4>
            <span class="badge badge--info">{{ t('rep.unitsSold') }}</span>
          </div>
          <ul v-if="bestSellers.length" class="rep-list">
            <li v-for="r in bestSellers" :key="r.key" class="rep-list__row">
              <span class="rep-list__label" :title="r.name">{{ r.name }}</span>
              <span class="rep-list__bar">
                <span class="rep-list__fill rep-list__fill--gold" :style="{ width: barPct(r.units, maxBestUnits) }"></span>
              </span>
              <span class="rep-list__value">{{ r.units }}</span>
            </li>
          </ul>
          <p v-else class="muted">{{ t('reports.empty') }}</p>
        </article>

        <article class="rep">
          <div class="rep__head">
            <h4 class="rep__title">{{ t('rep.inventoryPerf') }}</h4>
            <span class="badge badge--ok">{{ t('rep.sellThrough') }}</span>
          </div>
          <ul v-if="inventoryPerf.length" class="rep-list">
            <li v-for="r in inventoryPerf" :key="r.id" class="rep-list__row">
              <span class="rep-list__label" :title="r.name">{{ r.name }}</span>
              <span class="rep-list__bar">
                <span :class="['rep-list__fill', 'rep-list__fill--' + r.tone]" :style="{ width: r.pct + '%' }"></span>
              </span>
              <span class="rep-list__value">{{ r.pct }}%</span>
            </li>
          </ul>
          <p v-else class="muted">{{ t('reports.empty') }}</p>
        </article>

        <article class="rep">
          <div class="rep__head">
            <h4 class="rep__title">{{ t('rep.restockActivity') }}</h4>
            <span class="badge badge--warn">{{ t('rep.restocks') }}</span>
          </div>
          <div v-if="restockSeries.some((d) => d.qty)" class="rep-bars">
            <div
              v-for="(d, i) in restockSeries"
              :key="i"
              class="rep-bars__col"
              :title="`${d.label} · ${money(d.revenue)}`"
            >
              <span class="rep-bars__track">
                <span class="rep-bars__bar" :style="{ height: barPct(d.qty, maxRestockQty) }"></span>
              </span>
              <span class="rep-bars__label">{{ d.label }}</span>
            </div>
          </div>
          <p v-else class="muted">{{ t('reports.empty') }}</p>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { t } from '../store/i18n'
import catalog from '../store/catalog'
import SalesChartCard from '../components/SalesChartCard.vue'

const {
  bestSellers,
  inventoryPerf,
  restockSeries,
  maxBestUnits,
  maxRestockQty,
  barPct,
  money,
  downloadAnalytics,
  ensureLoaded
} = catalog

onMounted(ensureLoaded)
</script>
