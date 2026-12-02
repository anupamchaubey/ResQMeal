# ResQMeal — REST API Documentation

Base URL: `/api/v1`  
Interactive Swagger/OpenAPI UI: `/swagger-ui.html` (OpenAPI JSON: `/v3/api-docs`)  
Authentication: Bearer JWT (`Authorization: Bearer <token>`)

---

## 1. Authentication (`/api/v1/auth`)

| Method | Endpoint | Auth | Description | Status Codes |
|--------|----------|------|-------------|--------------|
| `POST` | `/api/v1/auth/register` | Public | Register Donor, NGO, or Courier with role profile | `201 Created`, `400`, `409 Conflict` |
| `POST` | `/api/v1/auth/login` | Public | Authenticate email/password and return JWT | `200 OK`, `401 Unauthorized` |
| `POST` | `/api/v1/auth/donor/waiver` | `DONOR` | Accept Good Samaritan digital liability waiver | `200 OK`, `403 Forbidden` |

---

## 2. Surplus Batches & 5-Stage Lifecycle (`/api/v1/batches`)

| Method | Endpoint | Auth | Description | Status Codes |
|--------|----------|------|-------------|--------------|
| `POST` | `/api/v1/batches` | `DONOR` | Stage 1–3: Log surplus + IoT telemetry, evaluate Arrhenius RSL gate, route to NGO matching or bio-waste | `201 Created`, `400` (waiver/validation) |
| `GET` | `/api/v1/batches/donor/my` | `DONOR` | List donor's logged batches & match counts | `200 OK` |
| `GET` | `/api/v1/batches/donor/receipts` | `DONOR` | List automated charitable tax-credit receipts | `200 OK` |
| `GET` | `/api/v1/batches/ngo/available` | `NGO` | Stage 3: List matched `AVAILABLE_FOR_CLAIM` batches ranked by $S_{ij}$ | `200 OK` |
| `GET` | `/api/v1/batches/ngo/claimed` | `NGO` | List batches claimed or received by NGO | `200 OK` |
| `POST` | `/api/v1/batches/{batchId}/claim` | `NGO` | Stage 3–4: Optimistic-lock claim + ALNS VRPTW courier dispatch | `200 OK`, `409 Conflict`, `400` |
| `POST` | `/api/v1/batches/{batchId}/feedback` | `NGO` | Stage 5: Submit quality rating (1–5) & acceptance; updates $A_{ij}$ | `200 OK`, `400`, `403` |

---

## 3. IoT Telemetry (`/api/v1/telemetry`)

| Method | Endpoint | Auth | Description | Status Codes |
|--------|----------|------|-------------|--------------|
| `POST` | `/api/v1/telemetry/ingest` | `DONOR`, `ADMIN` | Ingest station weight/temp/RH/NH3/CH4 reading & re-evaluate RSL | `201 Created`, `400` |
| `POST` | `/api/v1/telemetry/cooler` | `COURIER` | Ingest 4G/5G transit cooler temp & GPS; triggers breach alert if $> 8^\circ\text{C}$ | `201 Created`, `404` |
| `GET` | `/api/v1/telemetry/recent` | Authenticated | Fetch latest 50 telemetry readings | `200 OK` |

---

## 4. Courier & VRPTW Routes (`/api/v1/courier`)

| Method | Endpoint | Auth | Description | Status Codes |
|--------|----------|------|-------------|--------------|
| `GET` | `/api/v1/courier/routes/my` | `COURIER` | List ALNS VRPTW routes assigned to courier | `200 OK` |
| `GET` | `/api/v1/courier/routes/all` | `NGO`, `ADMIN` | View active/planned delivery routes for live tracking | `200 OK` |
| `POST` | `/api/v1/courier/stops/{stopId}/verify-qr` | `COURIER` | Stage 4–5: Scan QR token for pickup (`IN_TRANSIT`) or drop-off (`DELIVERED` + tax receipt) | `200 OK`, `400` (QR mismatch), `403` |

---

## 5. Administration (`/api/v1/admin`)

| Method | Endpoint | Auth | Description | Status Codes |
|--------|----------|------|-------------|--------------|
| `GET` | `/api/v1/admin/overview` | `ADMIN` | City KPIs, user roster, IoT station health, and audit logs | `200 OK`, `403` |
| `PATCH` | `/api/v1/admin/users/{userId}/status` | `ADMIN` | Verify or suspend a user account | `200 OK`, `404` |
| `POST` | `/api/v1/admin/stations/{stationId}/recalibrate` | `ADMIN` | Reset IoT station baseline calibration to `HEALTHY` | `200 OK`, `404` |

---

## 6. KPIs & Demand Forecasting (`/api/v1/kpi`)

| Method | Endpoint | Auth | Description | Status Codes |
|--------|----------|------|-------------|--------------|
| `GET` | `/api/v1/kpi/public` | Public | Anonymized FRR, MTTR, SRR, and Net Avoided $\Delta\text{GHG}$ | `200 OK` |
| `GET` | `/api/v1/kpi/forecast/donor` | `DONOR` | Kitchen overproduction analytics & prep recommendations | `200 OK` |
| `GET` | `/api/v1/kpi/forecast/city` | `ADMIN` | City-wide surplus category analytics | `200 OK` |
