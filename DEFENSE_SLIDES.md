# Defense Deck Outline — 12 Slides
### Merchant Wholesale & Restock System

> Target: **10–12 slides**, ~2 min each. Each slide lists a **title**, **on-slide bullets**, and
> **speaker notes** (what to say). Evidence values come from the live E2E run.

---

## Slide 1 — Title & one-line pitch
**On slide**
- Merchant Wholesale & Restock System
- Spring Cloud microservices · Vue 3 SPA · Nacos · OpenFeign · Sentinel · Redis
- Your name / course / date

**Speaker notes:** One sentence: "A store owner logs in, browses a wholesale catalog, and places
restock orders that are priced, charged, and stock-adjusted across independent services — with
gateway auth, load balancing, and resilience."

---

## Slide 2 — Problem statement & scope
**On slide**
- Manual wholesale restock is error-prone: pricing, credit, and stock live in different places
- Goal: model the restock lifecycle as an auditable, resilient multi-service workflow
- In scope: login, catalog, restock, dispatch, cancel, governance
- Out of scope: real payments, real inventory DB

**Speaker notes:** Frame the domain, not the tech. The value is *consistency* — one order must update
credit and stock together, and roll both back on cancel.

---

## Slide 3 — Architecture (the money slide)
**On slide**
- `restock-frontend :5173` (Vue 3 + Vite + Axios) → `api-gateway :7000`
- Gateway: `lb://` routes + global JWT filter + CORS(`:5173`)
- `service-merchant :8071` · `service-warehouse :8081/:8082` · `service-procurement :8091`
- Nacos `:8848` (discovery + dynamic config) · Sentinel (flow/degrade) · Redis (cache)

**Speaker notes:** Walk the README §1 diagram left-to-right. Emphasize: the browser only ever talks to
the gateway; the gateway and procurement discover peers by *service name* through Nacos.

---

## Slide 4 — Service responsibilities & contracts
**On slide**
- merchant: `POST /api/merchant/login` → JWT; credit balance
- warehouse: `GET /product/{id}`, `PUT /product/{id}/deduct|restore`, `GET /lb/port`
- procurement: `POST /restock`, `GET /orders`, `PUT /restock/{id}/dispatch|cancel`
- Shared `restock-common`: `Result<T>`, `BizException`, `JwtUtil`, `GlobalExceptionHandler`

**Speaker notes:** Point out the shared module — consistent `Result` envelope and one exception handler
mean identical error semantics across all services.

---

## Slide 5 — Domain rules (the logic)
**On slide**
- Pricing: `wholesalePrice × tierDiscount × promoRate` (2-dp HALF_UP); GOLD→0.90, else 0.95
- MOQ enforced; quantity ≤ available stock; sufficient credit required
- Lifecycle: `APPROVED → DISPATCHED` or `APPROVED → CANCELLED`
- Disabled account → `403`; wrong password → `401`

**Speaker notes:** Give the *worked example*: SKU-1001 = 380.00 × 0.90 × 0.98 × 5 = **1675.80**. Show
that rules are enforced server-side, not in the UI.

---

## Slide 6 — Restock orchestration (OpenFeign saga)
**On slide**
- `POST /restock`: read product → price → **deduct credit** → **deduct stock** → persist order
- Records `warehouseNode` = the warehouse instance that served the product read
- **Cancel = compensating transaction**: restore stock + refund credit
- Failure → `BizException` unwrapped from `Result`

**Speaker notes:** This is a hand-rolled saga with compensation. Call out the *observed rollback*:
credit 46648.40 → 48324.20 and stock restored exactly, cluster delta −5.

---

## Slide 7 — Governance I: gateway auth & CORS
**On slide**
- Global JWT filter at the edge; login whitelisted
- Missing/invalid token → **401** before reaching any service
- CORS scoped to `http://localhost:5173`; OPTIONS pass-through

**Speaker notes:** Security is *centralized* — services trust the gateway. Evidence: token-less call to
`/api/warehouse/lb/port` → 401; browser preflight returns the correct `Access-Control-Allow-Origin`.

---

## Slide 8 — Governance II: load balancing
**On slide**
- Two `service-warehouse` instances register under one name (`:8081`, `:8082`)
- Spring Cloud LoadBalancer round-robins client-side
- Verified: 10 LB pings → **8081=5, 8082=5**

**Speaker notes:** Emphasize horizontal scale-out with zero client change and zero central LB — this is
the "why microservices" payoff.

---

## Slide 9 — Governance III: Sentinel resilience
**On slide**
- `@SentinelResource` on restock + degrade-test
- Flow rule **QPS=5** → `blockHandler` → **429**
- Exception → `fallback` → **503**; `exceptionsToIgnore = BizException` (business errors stay 4xx)
- Verified: 30-call burst → **200×5, 429×25**; failure path → **503**

**Speaker notes:** Two distinct safety nets: *throttling* (protect capacity) vs *degradation* (fail
gracefully). The ignored-exception point shows governance doesn't mask legitimate domain errors.

---

## Slide 10 — Caching & dynamic config
**On slide**
- Spring Cache (Redis) on warehouse catalog; **fails gracefully** if Redis is down
- Nacos dynamic config: `bulk.discount.rate` via `@RefreshScope`
- Change in Nacos → `POST /actuator/refresh` → new promo rate, **no restart**

**Speaker notes:** "Configuration is data, not code." Demo the live promo-rate change if time allows.

---

## Slide 11 — Verification results (evidence)
**On slide**
| Check | Result |
|---|---|
| Nacos registration | 4 services; warehouse ×2 healthy |
| Login / JWT | 200, token 253 chars, credit 50000.00 |
| Restock | 200, total 1675.80, credit 50000→48324.20, stock −5 |
| Dispatch | APPROVED → DISPATCHED |
| Cancel rollback | credit +1675.80, stock +5, → CANCELLED |
| LB alternation | 8081=5 / 8082=5 |
| Sentinel burst | 200×5 / 429×25 |
| Degradation | 503 |
| Auth | 401 (missing/invalid) · 403 (disabled) |

**Speaker notes:** This table *is* the proof. Read the rollback row slowly — it's the hardest invariant
and it held exactly.

---

## Slide 12 — Trade-offs, limitations & roadmap
**On slide**
- **H2 in-memory per instance** → cluster stock is per-node (demo convenience, not production)
- **Saga + compensation, not distributed transactions** → eventual consistency, no 2PC
- **HS256 shared-secret JWT** → simple; production would use asymmetric keys / IdP
- **Sentinel in-process** → per-instance limits; production would use a cluster/dashboard
- Roadmap: real DB per service, outbox/event-driven saga, observability (metrics/tracing)

**Speaker notes:** Show honest engineering maturity. The strongest answer to "what would you change?"
is: swap in durable per-service databases and an event-driven saga with an outbox, keeping the same
domain rules.
