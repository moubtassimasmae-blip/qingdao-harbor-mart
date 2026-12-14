# Payment QR images

This folder is served by Vite at the site root, so any file here is reachable
at `/qr/<file>`.

The checkout QR panel ([PaymentPanel.vue](../../src/components/PaymentPanel.vue))
resolves the on-screen QR in this order:

1. **Provider QR** — a scannable `codeUrl` returned by the payment gateway
   (rendered to a `<canvas>` with `qrcode`).
2. **Static merchant QR** — the images below, shown inside the scanner frame
   with `object-fit: contain`.
3. **Fallback graphic** — a built-in SVG placeholder shown when no custom
   image has been placed here yet.

## Drop-in files

Place your real merchant QR images here using these exact names:

| Method     | File name         | Enabled path            |
| ---------- | ----------------- | ----------------------- |
| Alipay     | `alipay-qr.png`   | `/qr/alipay-qr.png`     |
| WeChat Pay | `wechat-qr.png`   | `/qr/wechat-qr.png`     |

The paths are defined once in
[`src/store/payments.js`](../../src/store/payments.js) as `STATIC_QR`. If a file
is missing, the `<img>` `@error` handler falls back to the placeholder graphic
automatically — no code change is required.

> **Sandbox / demo note:** these QR images are for demonstration only. No live
> payment gateway credentials are configured, so scanning them does not move
> real money. To enable live payments you must supply real gateway credentials
> (and provider-issued merchant QR codes) via the backend payment service.
