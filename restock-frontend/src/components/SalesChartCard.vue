<template>
  <section class="card">
    <div class="card__head">
      <h3 class="card__title">{{ t('reports.title') }}</h3>
      <div class="card__head-tools">
        <div class="chart-tabs">
          <button
            v-for="r in RANGES"
            :key="r"
            type="button"
            :class="['chart-tab', { 'chart-tab--active': range === r }]"
            @click="range = r"
          >{{ t('reports.' + r) }}</button>
        </div>
        <button class="btn btn--ghost btn--sm" type="button" @click="downloadReport">{{ t('reports.download') }}</button>
      </div>
    </div>

    <div class="reports">
      <div class="chart-figure">
        <svg class="chart-svg" :viewBox="`0 0 ${chart.W} ${chart.H}`" role="img" :aria-label="t('reports.title')">
          <!-- gridlines + revenue axis -->
          <g>
            <template v-for="(tk, i) in chart.ticks" :key="'g' + i">
              <line :x1="chart.PAD_L" :x2="chart.W - chart.PAD_R" :y1="tk.y" :y2="tk.y" stroke="#ebdcc9" stroke-width="1" />
              <text :x="chart.PAD_L - 10" :y="tk.y + 4" text-anchor="end" class="chart-axis">{{ tk.label }}</text>
            </template>
          </g>
          <!-- revenue area + line (caramel) -->
          <path :d="chart.area" fill="rgba(183,122,67,0.16)" />
          <path :d="chart.revLine" fill="none" stroke="#b77a43" stroke-width="2.6" stroke-linejoin="round" stroke-linecap="round" />
          <!-- orders line (espresso) -->
          <path :d="chart.ordLine" fill="none" stroke="#422719" stroke-width="2" stroke-dasharray="6 5" stroke-linejoin="round" stroke-linecap="round" />
          <!-- data points -->
          <circle v-for="(p, i) in chart.pts" :key="'p' + i" :cx="p.x" :cy="p.yRev" r="2.8" fill="#b77a43" />
          <!-- x axis labels -->
          <text v-for="(l, i) in chart.xLabels" :key="'x' + i" :x="l.x" :y="chart.H - 10" text-anchor="middle" class="chart-axis">{{ l.label }}</text>
        </svg>
        <div v-if="!chart.hasData" class="chart-empty">{{ t('reports.empty') }}</div>
      </div>

      <div class="chart-legend">
        <span class="chart-legend__item"><span class="chart-legend__swatch chart-legend__swatch--revenue"></span>{{ t('reports.revenue') }} ({{ money(chart.maxRev) }} max)</span>
        <span class="chart-legend__item"><span class="chart-legend__swatch chart-legend__swatch--orders"></span>{{ t('reports.orders') }} ({{ chart.maxOrd }} max)</span>
      </div>
    </div>
  </section>
</template>

<script setup>
import { t } from '../store/i18n'
import catalog from '../store/catalog'

const { RANGES, range, chart, money, downloadReport } = catalog
</script>
