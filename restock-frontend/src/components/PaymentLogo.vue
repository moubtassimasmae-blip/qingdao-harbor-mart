<template>
  <!--
    Reusable, crisp payment brand lock-up (icon + wordmark).
    Pure inline SVG so it stays sharp at any size and needs no image assets.
    Official brand colours: Alipay #1677FF · WeChat Pay #07C160 ·
    Visa #1A1F71 · Mastercard #EB001B/#F79E1B/#FF5F00 · UnionPay #E21836/#00447C/#007B84.
  -->
  <span
    class="paylogo"
    :class="['paylogo--' + size]"
    role="img"
    :aria-label="label"
    v-html="markup"
  ></span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  /** Brand id: alipay | wechat | visa (Visa/Mastercard) | unionpay | paypal. */
  id: { type: String, required: true },
  /** Visual size of the lock-up. */
  size: { type: String, default: 'md' },
  /** Accessible label; defaults to the brand id. */
  ariaLabel: { type: String, default: '' }
})

const FONT = 'Inter, "Helvetica Neue", Arial, sans-serif'
const CJK = '"PingFang SC", "Microsoft YaHei", "Noto Sans SC", sans-serif'

/* WeChat Pay — green speech bubble (official mark) */
const WECHAT_PATH =
  'M661.3 234.3c-148.4 0-268.8 107.5-268.8 240 0 72 35.6 136.9 92 181.6l-23.3 70.3 80-41.2c36.7 9.8 76.2 15.3 117.5 15.3 148.4 0 268.8-107.5 268.8-240 0.1-132.5-120.3-240-268.7-240zM571.7 394.3c-14.8 0-26.9-10.7-26.9-24s12.1-24 26.9-24 26.9 10.7 26.9 24-12 24-26.9 24z m179.2 0c-14.8 0-26.9-10.7-26.9-24s12.1-24 26.9-24 26.9 10.7 26.9 24-12.1 24-26.9 24zM395.7 65.3C212 65.3 63 205.1 63 377.3c0 98.7 48.2 187.3 125 248.6L158.4 722l104.2-53.8c46 12.3 95.3 19.3 147.2 19.3 15.1 0 29.8-0.6 44.4-1.8-6.9-19.6-10.6-40.7-10.6-62.5 0-163.5 147.6-296.1 329.7-296.1 22.4 0 44.2 2 65.1 5.8 0.4-3.6 0.6-7.3 0.6-10.9 0-172.2-149.1-312-332.9-312z m-145 220.7c-19.3 0-35-13.9-35-31.2s15.7-31.2 35-31.2 35 13.9 35 31.2-15.7 31.2-35 31.2z m208.3 0c-19.3 0-35-13.9-35-31.2s15.7-31.2 35-31.2 35 13.9 35 31.2-15.7 31.2-35 31.2z'

/* PayPal — official two-tone overlapping "P" mark */
const PAYPAL_DARK =
  'M852 355.7c-13.6-66.4-53.7-122-113.1-156.4-53.4-31-118-47.3-191.9-47.3H264.8c-23.7 0-44.3 17.1-48.4 40.5L108.1 829c-3.1 17.6 10.4 33.5 28.3 33.5h164.8c18.9 0 35.4-13.7 38.7-32.3l0.8-4.7 48.6-308.5c3.3-21 21.3-36.4 42.6-36.4h68.2c161.8 0 287.6-65.7 324.7-254.6 9.4-48 7.3-88.3-24.8-118.8l-1.5-1.5z'
const PAYPAL_LIGHT =
  'M852 355.7c-13.6-66.4-53.7-122-113.1-156.4-10.4-6-21.2-11.4-32.5-16.1-23.7 131.8-106.8 214.6-259.4 214.6h-68.2c-21.3 0-39.3 15.4-42.6 36.4L287.6 742.7c-3.3 21 14.7 38.7 36 38.7h136.5c18.9 0 35.4-13.7 38.7-32.3l0.8-4.7 33.4-211.7c3.3-21 21.3-36.4 42.6-36.4h41.4c161.8 0 287.6-65.7 324.7-254.6 9.4-48 7.3-88.3-24.8-118.8l-1.5-1.5z'

const LOGOS = {
  /* Alipay — #1677FF rounded-square badge with the 支 glyph + wordmark */
  alipay:
    '<svg viewBox="0 0 132 44" xmlns="http://www.w3.org/2000/svg">' +
    '<rect x="4" y="7" width="30" height="30" rx="8.5" fill="#1677FF"/>' +
    `<text x="19" y="28.5" text-anchor="middle" font-size="18" font-weight="700" fill="#FFFFFF" font-family='${CJK}'>支</text>` +
    `<text x="43" y="28" font-size="18" font-weight="800" fill="#1677FF" font-family='${FONT}' letter-spacing="-0.4">Alipay</text>` +
    '</svg>',

  /* WeChat Pay — #07C160 speech bubble + check emblem + 微信支付 */
  wechat:
    '<svg viewBox="0 0 158 44" xmlns="http://www.w3.org/2000/svg">' +
    '<g transform="translate(2,6) scale(0.031)">' +
    `<path d="${WECHAT_PATH}" fill="#07C160"/>` +
    '</g>' +
    '<circle cx="30" cy="30" r="8.6" fill="#07C160"/>' +
    '<path d="M26.4 30.2l2.6 2.6 5-6.1" fill="none" stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>' +
    `<text x="44" y="28" font-size="16" font-weight="800" fill="#141414" font-family='${CJK}'>微信支付</text>` +
    '</svg>',

  /* Visa + Mastercard — #1A1F71 italic VISA and the overlapping MC circles */
  visa:
    '<svg viewBox="0 0 186 44" xmlns="http://www.w3.org/2000/svg">' +
    `<text x="2" y="29" font-size="20" font-weight="800" font-style="italic" fill="#1A1F71" font-family='${FONT}' letter-spacing="-0.8">VISA</text>` +
    '<circle cx="78" cy="22" r="12" fill="#EB001B"/>' +
    '<circle cx="96" cy="22" r="12" fill="#F79E1B"/>' +
    '<path d="M87 14.1A12 12 0 0 0 87 29.9A12 12 0 0 0 87 14.1Z" fill="#FF5F00"/>' +
    `<text x="113" y="26.5" font-size="12.5" font-weight="700" fill="#141414" font-family='${FONT}' letter-spacing="-0.4">mastercard</text>` +
    '</svg>',

  /* UnionPay — #E21836 / #00447C / #007B84 slanted emblem + UnionPay / 银联 */
  unionpay:
    '<svg viewBox="0 0 172 44" xmlns="http://www.w3.org/2000/svg">' +
    '<g transform="skewX(-11)">' +
    '<rect x="16" y="7" width="19" height="30" rx="3" fill="#E21836"/>' +
    '<rect x="31" y="7" width="19" height="30" rx="3" fill="#00447C"/>' +
    '<rect x="46" y="7" width="19" height="30" rx="3" fill="#007B84"/>' +
    '</g>' +
    `<text x="80" y="24" font-size="16" font-weight="800" fill="#1C1917" font-family='${FONT}'>UnionPay</text>` +
    `<text x="80" y="38" font-size="12" font-weight="700" fill="#75442D" font-family='${CJK}'>银联</text>` +
    '</svg>',

  /* PayPal — official two-tone mark + italic wordmark */
  paypal:
    '<svg viewBox="0 0 152 44" xmlns="http://www.w3.org/2000/svg">' +
    '<g transform="translate(2,5) scale(0.033)">' +
    `<path d="${PAYPAL_DARK}" fill="#253B80"/>` +
    `<path d="${PAYPAL_LIGHT}" fill="#179BD7"/>` +
    '</g>' +
    `<text x="46" y="28" font-size="17" font-weight="800" font-style="italic" fill="#253B80" font-family='${FONT}' letter-spacing="-0.4">PayPal</text>` +
    '</svg>',

  /* Generic card fallback */
  generic:
    '<svg viewBox="0 0 120 44" xmlns="http://www.w3.org/2000/svg">' +
    '<rect x="6" y="11" width="34" height="22" rx="4" fill="none" stroke="#75442D" stroke-width="2.4"/>' +
    '<path d="M6 18h34" stroke="#75442D" stroke-width="3"/>' +
    `<text x="48" y="28" font-size="14" font-weight="700" fill="#75442D" font-family='${FONT}'>Pay</text>` +
    '</svg>'
}

const markup = computed(() => LOGOS[props.id] || LOGOS.generic)
const label = computed(() => props.ariaLabel || props.id)
</script>
