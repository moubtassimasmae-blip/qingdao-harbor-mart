# 5–8 Minute Live Demo Script
### Merchant Wholesale & Restock System

> **Total run time: ~7 min.** Timings are cumulative. Everything below was executed and verified
> end-to-end on a clean stack (see `e2e-report`). Numbers in *italics* are the observed values — read
> them off screen during the demo.
>
> **Pre-flight (before the clock starts):** Nacos `:8848`, `service-merchant :8071`,
> `service-warehouse :8081` + `:8082`, `service-procurement :8091`, `api-gateway :7000`,
> `restock-frontend :5173`, all running. Tabs open: Nacos console, the SPA `http://localhost:5173`,
> and a terminal for `curl`.

---

## 0:00 – 0:40 | Hook & architecture (40 s)

**Say:** "This is a Spring Cloud microservice platform for wholesale restock. A store owner logs in,
browses a bulk catalog, and places restock orders that are priced, charged, and stock-deducted across
services — all behind a gateway with JWT auth, load balancing, and Sentinel resilience."

**Do:** Show the architecture diagram in `README.md` §1 (browser → gateway :7000 → merchant/warehouse/
procurement, with Nacos + Sentinel on the side). Name the 4 registered services.

---

## 0:40 – 1:40 | Nacos service discovery (60 s)

**Do:** Open <http://localhost:8848/nacos> → **Services → Service List**.

**Say & Point:**
- *4 services:* `api-gateway`, `service-merchant`, `service-warehouse`, `service-procurement`.
- `service-warehouse` shows **2 healthy instances** — `:8081` and `:8082` — both `healthy=true`.
- "Every instance self-registered on boot; the gateway and procurement find peers by name, not by IP."

---

## 1:40 – 2:30 | Login + JWT issuance (50 s)

**Do (browser):** Go to `/login`, click **Quick fill** (`owner_alex` / `123456`), **Sign in**.

**Say:** "Login hits `POST /api/merchant/login` via the gateway. The merchant service validates the
password and issues a **JWT**; the SPA stores it in `localStorage` and attaches it as
`Authorization: Bearer <token>` on every later call."

**Point:** DevTools → Application → Local Storage → `token` present. *(token length 253)*
Dashboard shows *store = Qingdao Harbor Mart, tier = GOLD, credit = 50000.00*.

---

## 2:30 – 3:40 | Restock order → dispatch → cancel rollback (70 s)

**Do (Dashboard):** On SKU-1001 (*price 380.00, MOQ 5, promo 0.98*), **Quick Restock** with quantity **5**.

**Say:** "Procurement orchestrates over OpenFeign: it reads the product, applies the tier + promo
pricing, deducts credit at the merchant, and deducts stock at the warehouse."

**Point:** Result card → *orderId=1, total=1675.80, status=APPROVED, warehouseNode=8081*.
Credit *50000.00 → 48324.20* (exactly the order total).

**Do (Orders page):** On order 1 click **Dispatch** → status *APPROVED → DISPATCHED*.
Place a **second** restock (qty 5), then click **Cancel** on it.

**Say:** "Cancel is a compensating transaction — it restores stock and refunds credit."
**Point:** *credit 46648.40 → 48324.20* (full refund of 1675.80); *status = CANCELLED*; stock restored.

---

## 3:40 – 4:30 | LoadBalancer alternation (50 s)

**Do (Orders page):** Click **LoadBalancer ping ×10**.

**Say:** "The warehouse runs two instances under one Nacos service name. Spring Cloud LoadBalancer
round-robins the calls."

**Point:** Result → *8081, 8082, 8082, 8082, 8081, 8082, 8081, 8081, 8081, 8082 → tally 8081=5, 8082=5*.
"Roughly even split — the cluster behaves as one logical warehouse."

---

## 4:30 – 5:40 | Sentinel throttle + degradation (70 s)

**Do (Orders page):** Click **Sentinel QPS burst (30)**.

**Say:** "I set a QPS=5 flow rule on the restock/degrade resource with a `blockHandler`. The 30-call
burst lets 5 through and throttles the rest."
**Point:** *code200=5, code429=25* — the SPA shows a friendly "rate limited, try again" notice on 429.

**Do:** Trigger the degradation path (`GET /api/procurement/degrade/test?fail=true`, when not throttled).

**Say:** "When the downstream call fails, the Sentinel `fallback` returns **503** with a graceful
message instead of surfacing a stack trace."
**Point:** *code=503 ("Degrade test ... fallback")*. SPA shows the degradation notice.

---

## 5:40 – 6:30 | 401 token rejection + CORS (50 s)

**Do (terminal):**
```powershell
curl.exe -i http://localhost:7000/api/warehouse/lb/port
```
**Say:** "No token → the gateway's global JWT filter rejects at the edge before it ever reaches a
service." **Point:** *HTTP 401, {"code":401,...}*.

**Do:** Same call with a garbage token → *401*. Then show DevTools Network on a real browser call:
`Access-Control-Allow-Origin: http://localhost:5173`.

**Say:** "Login is whitelisted, CORS is scoped to the SPA origin, and everything else needs a valid token."

---

## 6:30 – 7:00 | Wrap-up (30 s)

**Say:** "In seven minutes we saw discovery, JWT auth, cross-service restock orchestration with credit
and stock update **and rollback**, client-side load balancing, and two layers of Sentinel resilience —
all verified live. The full verification matrix is in `README.md` §6."

**Optional (if time):** Nacos dynamic config — change `bulk.discount.rate` in Nacos, hit
`POST http://localhost:8081/actuator/refresh`, re-ping LB and show the new promo rate with no restart.

---

### Fallback / recovery tips
- **A service is missing in Nacos?** Check its console log for the gRPC line
  `grpc client connection server:127.0.0.1 ... :9848` — if absent, the client picked IPv6; restart with
  `NACOS_ADDR=127.0.0.1:8848` and `-Djava.net.preferIPv4Stack=true`.
- **Sentinel burst returns all 200?** The rule may not have loaded; confirm `FlowRuleManager.loadRules`
  ran in the procurement startup log.
- **Cancel/credit numbers off?** Re-read the Orders table — cancel refunds exactly the order total and
  restores exactly the ordered quantity.
