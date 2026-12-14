# Merchant Wholesale & Restock System

A Spring Cloud microservice course project that models a **wholesale restock platform**: a store owner
logs in, browses a bulk catalog, places restock orders, and manages order dispatch / cancellation —
all through a Vue 3 SPA talking to a Spring Cloud Gateway, with Nacos, OpenFeign, client-side load
balancing, Sentinel resilience and Redis caching / Nacos dynamic config.

---

## 1. Architecture at a glance

```
                        ┌───────────────────────────┐
   Browser  ──────────► │  restock-frontend  :5173  │  Vue 3 + Vite + Axios
   (SPA)                └─────────────┬─────────────┘
                                      │  http://localhost:7000
                        ┌─────────────▼─────────────┐
                        │      api-gateway  :7000   │  Spring Cloud Gateway
                        │  • lb:// routes           │  • global JWT filter
                        │  • CORS for :5173         │  • OPTIONS pass-through
                        └───┬───────────┬───────────┘
              /api/merchant/**│  /api/warehouse/**  │  /api/procurement/**
                ┌─────────────▼───┐   ┌─────────────▼─────────────┐
                │service-merchant │   │ service-warehouse 8081/8082│
                │      :8071      │   │  (client-side LoadBalancer)│
                │  login + JWT    │   └─────────────┬─────────────┘
                └───────▲─────────┘                 │ OpenFeign
                        │  OpenFeign                │
                ┌───────┴───────────────────────────▼──────────┐
                │            service-procurement  :8091         │
                │  restock orchestration + Alibaba Sentinel     │
                └───────────────────────────────────────────────┘

        Nacos  :8848  → service discovery + dynamic config (@RefreshScope)
        Redis  :6379  → Spring Cache (optional; degrades gracefully if absent)
        Sentinel dashboard :8858 (optional)
```

| Module | Port | Role |
|---|---|---|
| `restock-common` | – | Shared DTOs, `Result<T>`, `BizException`, `JwtUtil`, `GlobalExceptionHandler` |
| `service-merchant` | `8071` | Store owner login (issues JWT) + credit balance |
| `service-warehouse` | `8081` / `8082` | Bulk catalog, stock, promo rate (run two instances) |
| `service-procurement` | `8091` | Restock order orchestration (OpenFeign) + Sentinel |
| `api-gateway` | `7000` | Routing, JWT auth filter, CORS |
| `restock-frontend` | `5173` | Vue 3 + Vite SPA (Vite dev server) |

---

## 2. Prerequisites

| Tool | Version used in this environment |
|---|---|
| JDK | Temurin **17** (`java -version` → 17.x) |
| Maven | `C:\tools\apache-maven-3.10.2\apache-maven-3.10.2\bin\mvn.cmd` (not on `PATH`) |
| Node.js | **v26.13.0** |
| npm | **11.20.0** |
| Nacos | **2.3.0** (`courseware-refs\nacos-server-2.3.0.zip`) — optional but recommended |
| Redis | optional (cache falls back gracefully when absent) |

> **Maven note:** `mvn` is not on the `PATH`. Every command below uses the full path.
> In PowerShell set a variable once per session:
> ```powershell
> $mvn = "C:\tools\apache-maven-3.10.2\apache-maven-3.10.2\bin\mvn.cmd"
> ```

---

## 3. Build everything (backend)

From the project root `expense-cloud`:

```powershell
$mvn = "C:\tools\apache-maven-3.10.2\apache-maven-3.10.2\bin\mvn.cmd"
& $mvn clean package -DskipTests -B
```

Expected: **BUILD SUCCESS** for all 6 Maven modules (`restock-cloud`, `restock-common`,
`service-merchant`, `service-warehouse`, `service-procurement`, `api-gateway`), each service
repackaged into an executable `*-1.0-SNAPSHOT.jar`.

The frontend is **not** part of the Maven reactor — build it separately (section 6).

---

## 4. Startup order (run each command in its own terminal)

> Start the infrastructure first, then services, then the gateway, then the UI.
> All commands assume the project root `C:\Users\Hadilshy\Desktop\4th year\architecture\final project\expense-cloud`.

### Step 1 — Nacos server (`:8848`) *[recommended]*

```powershell
# Unzip courseware-refs\nacos-server-2.3.0.zip, then:
cd <nacos>\bin
.\startup.cmd -m standalone
```

Open <http://localhost:8848/nacos> (default login `nacos` / `nacos`) to see registered services.

**No Nacos?** Every service can run discovery-free by setting `NACOS_ENABLED=false`
(e.g. `$env:NACOS_ENABLED="false"`). Load balancing then needs static instances — skip the
dual-instance LB demo in that case.

### Step 2 — service-merchant (`:8071`)

```powershell
& $mvn -pl service-merchant  spring-boot:run
# or: java -jar service-merchant\target\service-merchant-1.0-SNAPSHOT.jar
```

### Step 3 — service-warehouse, instance A (`:8081`)

```powershell
& $mvn -pl service-warehouse spring-boot:run
```

### Step 4 — service-warehouse, instance B (`:8082`) — *new terminal*

```powershell
& $mvn -pl service-warehouse spring-boot:run "-Dspring-boot.run.profiles=instance2"
# or: java -jar service-warehouse\target\service-warehouse-1.0-SNAPSHOT.jar --spring.profiles.active=instance2
```

Both register under the service name `service-warehouse`, so client-side LoadBalancer alternates
between them.

### Step 5 — service-procurement (`:8091`)

```powershell
& $mvn -pl service-procurement spring-boot:run
```

### Step 6 — api-gateway (`:7000`)

```powershell
& $mvn -pl api-gateway spring-boot:run
```

### Step 7 — restock-frontend (`:5173`)

```powershell
cd restock-frontend
npm install
npm run dev
```

Open **<http://localhost:5173>**. All API calls go to **<http://localhost:7000>** (the gateway).

---

## 5. Demo walkthrough

1. **Login** — open `/login`, click a demo account or **Quick fill** (`owner_alex` / `123456`), then **Sign in**.
   The SPA stores the JWT returned by `POST /api/merchant/login` in `localStorage`.
2. **Dashboard** (`/dashboard`) — KPI cards (store name, tier, credit balance, active warehouse port),
   the live Nacos promo rate, and the bulk catalog. Click **Quick Restock** on any SKU, pick a quantity
   (≥ MOQ), submit → shows the aggregated `RestockOrderAggregateVO`.
3. **Orders & Governance** (`/orders`) — list restock orders, then:
   - **Dispatch** / **Cancel** an `APPROVED` order (cancel rolls back stock + credit).
   - **Sentinel QPS burst (30)** → mix of `200` / `429` (throttle) / `503` (degradation).
   - **LoadBalancer ping ×10** → shows `8081` / `8082` alternation.
   - **Token-less request** → verified clean `401` from the gateway.

### Demo accounts (seeded in H2)

| Username | Password | Tier | Credit | Note |
|---|---|---|---|---|
| `owner_alex` | `123456` | GOLD | 50,000 | primary demo account |
| `owner_bella` | `123456` | SILVER | 20,000 | |
| `owner_dana` | `123456` | GOLD | 500 | low credit → triggers insufficient-credit rejection |
| `owner_chris` | `123456` | SILVER | 0 | disabled → `403` on login |

---

## 6. Verification checks

| Check | How | Expected |
|---|---|---|
| Backend builds | `& $mvn clean package -DskipTests -B` | BUILD SUCCESS, 6 modules |
| Frontend builds | `cd restock-frontend; npm run build` | `dist/` produced, no errors |
| Frontend dev server | `npm run dev` | served on `http://localhost:5173` |
| Gateway routing | `curl http://localhost:7000/api/merchant/login -X POST -H "Content-Type: application/json" -d '{"username":"owner_alex","password":"123456"}'` | `Result` with `token` + merchant |
| JWT enforcement | same call to `/api/warehouse/lb/port` **without** token | HTTP `401` + `{"code":401,...}` |
| CORS | Load `http://localhost:5173` and watch the Network tab | `Access-Control-Allow-Origin: http://localhost:5173` on responses |
| Load balancing | `GET /api/warehouse/lb/port` ×10 (with token) | `servedByPort` alternates `8081` / `8082` |
| Sentinel throttle | rapid calls to `/api/procurement/degrade/test` | `code:429` (`blockHandler`) under QPS burst |
| Sentinel degrade | `GET /api/procurement/degrade/test?fail=true` | `code:503` (`fallback`) |
| Redis cache | stop Redis, browse catalog | service stays up (cache degrades gracefully) |
| Nacos dynamic config | change `bulk.discount.rate` in Nacos → `POST http://localhost:8081/actuator/refresh` | new rate returned by `/api/warehouse/lb/port` without restart |

---

## 7. Nacos dynamic configuration (optional)

Create a data-id **`service-warehouse.yaml`** in the Nacos `DEFAULT_GROUP` to override the promo rate
live:

```yaml
bulk:
  discount:
    rate: 0.95   # change me, then POST /actuator/refresh on :8081
```

- `service-warehouse` imports it via `spring.config.import: optional:nacos:service-warehouse.yaml`
  (the `optional:` prefix keeps local runs working when Nacos is absent).
- `WarehousePromoConfig` is `@RefreshScope`, so the new value is applied **without restarting**.
- Toggle with `NACOS_CONFIG_ENABLED=false` to disable config import.

---

## 8. Tech stack

Spring Boot **3.0.2** · Spring Cloud **2022.0.0** · Spring Cloud Alibaba **2022.0.0.0** ·
Nacos · OpenFeign + Spring Cloud LoadBalancer · Spring Cloud Gateway · Alibaba Sentinel ·
Spring Cache + Redis · MyBatis-Plus · H2 (`MODE=MySQL`) · jjwt 0.11.5 · Vue 3 + Vite + Axios.
