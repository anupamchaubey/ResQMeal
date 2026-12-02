# ResQMeal — Smart Food Waste Management and Redistribution System

## 1. Project Introduction
**ResQMeal** is a full-stack digital food-rescue and redistribution platform built from the four-tier architecture defined in *Smart Food Waste Management and Redistribution System Using Digital Technology* (Paramveer Singh, Anupam Chaubey, Dr. Anjaneyulu Kunchala — Galgotias University).

## 2. Problem Statement
Global food systems discard 1.05 billion tonnes of edible food annually while 783 million people face acute food insecurity and decomposing organic waste generates 8–10% of global GHG emissions. Traditional charitable recovery relies on phone calls and manual spreadsheets, introducing coordination lags and cold-chain breaks that spoil food before delivery.

## 3. Objectives
- Automate surplus capture with objective IoT freshness telemetry (weight, temperature, RH, NH3/CH4 VOCs, QR/RFID).
- Enforce food safety via Arrhenius thermal-exposure Remaining Shelf Life (RSL) gating ($\hat{L}_b(t) \ge 2.0\text{ h}$).
- Pair commercial donors with verified NGOs using multi-criteria geospatial utility scoring ($S_{ij}$) and optimistic locking.
- Optimize multi-stop refrigerated pickups via an Adaptive Large Neighborhood Search (ALNS) VRPTW solver.
- Track verifiable QR chain-of-custody, charitable tax receipts, and quantitative ESG KPIs (FRR, MTTR, SRR, $\Delta\text{GHG}$).

## 4. Main Features
- **Commercial Donor Portal**: Good Samaritan digital waiver, surplus logging + IoT station simulator, instant Fresh/Bio-Waste safety badges, automated tax receipts, and kitchen overproduction analytics.
- **NGO & Shelter Portal**: Real-time matched surplus feed ranked by $S_{ij}$, one-click optimistic-lock claiming, live courier tracking, and post-delivery quality rating.
- **Courier Portal**: ALNS VRPTW ordered route stops, QR custody verification at pickup and drop-off, and 4G/5G cooler temperature telemetry with thermal breach alerts.
- **Admin Control**: City-wide ESG KPIs, stakeholder credentialing, IoT sensor drift monitoring & recalibration, and regulatory audit logs.

## 5. Technology Stack
- **Backend**: Java 21, Spring Boot 3.5.0, Spring Web, Spring Data JPA, Spring Security, JJWT, Bean Validation, springdoc-openapi (Swagger), Maven, Lombok.
- **Database**: MySQL 8 (H2 in-memory MySQL mode for isolated automated tests).
- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, React Router, Axios, Lucide Icons.
- **Deployment**: Docker, Docker Compose, Nginx.

## 6. Architecture Overview
4-Tier Decoupled Architecture:
1. **Sensing & Data Acquisition** (IoT station simulator & payload ingestion)
2. **Network & Communication** (Wi-Fi, BLE/Zigbee, LPWAN, 4G/5G protocol metadata)
3. **Intelligent Processing & Matching** (`RslEstimationService`, `MatchingService`, `VrptwSolverService`, `KpiService`)
4. **Application & Stakeholder Services** (4 role-based React portals)

## 7. Project Folder Structure
```text
resqmeal/
├── backend/                  # Spring Boot 3.5.0 REST API (Java 21)
│   ├── src/main/java/com/resqmeal/
│   │   ├── config/           # Security, OpenAPI, DataSeeder
│   │   ├── controller/       # REST Controllers
│   │   ├── dto/              # Request/Response DTOs
│   │   ├── entity/           # JPA Entities
│   │   ├── enums/            # Domain Enums
│   │   ├── exception/        # Centralized Exception Handling
│   │   ├── mapper/           # Entity -> DTO Mappers
│   │   ├── repository/       # Spring Data JPA Repositories
│   │   ├── security/         # JWT Filter & UserDetailsService
│   │   ├── service/          # RSL, Matching, VRPTW, Batch, KPI, Admin
│   │   └── validation/       # Batch State Transition Validator
│   └── Dockerfile
├── frontend/                 # React + TypeScript + Vite + Tailwind
│   ├── src/
│   │   ├── api/              # Axios client with JWT interceptor
│   │   ├── components/       # Layout, Status Badges
│   │   ├── context/          # AuthContext
│   │   ├── pages/            # Landing, Login, Donor, NGO, Courier, Admin
│   │   └── types/            # TypeScript interfaces
│   ├── nginx.conf
│   └── Dockerfile
├── docker-compose.yml
├── .env.example
├── PROJECT_REQUIREMENTS.md
├── ASSUMPTIONS.md
├── IMPLEMENTATION_PLAN.md
├── DATABASE_DESIGN.md
└── API_DOCUMENTATION.md
```

## 8. Database Overview
13 normalized relational tables in MySQL 8 (`users`, `donor_profiles`, `ngo_profiles`, `courier_vehicles`, `iot_stations`, `surplus_batches`, `telemetry_readings`, `batch_matches`, `delivery_routes`, `route_stops`, `delivery_feedback`, `tax_receipts`, `audit_logs`). See [DATABASE_DESIGN.md](DATABASE_DESIGN.md).

## 9. API Overview
RESTful JSON endpoints under `/api/v1/*` with Swagger UI at `/swagger-ui.html`. See [API_DOCUMENTATION.md](API_DOCUMENTATION.md).

## 10. Installation & Environment Configuration
Copy `.env.example` to `.env` and update secrets before production use:
```bash
cp .env.example .env
```

## 11. Local Execution Instructions
**Backend** (requires Java 21, Maven 3.9+, and MySQL 8 running on `localhost:3306`):
```bash
cd backend
mvn spring-boot:run
```
**Frontend** (requires Node 20+):
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

## 12. Docker Execution Instructions
Run the complete stack (MySQL 8 + Spring Boot Backend + React/Nginx Frontend):
```bash
docker compose up --build -d
```
Access the app at `http://localhost` and Swagger UI at `http://localhost:8080/swagger-ui.html`.

## 13. Test Execution Instructions
Run the backend unit & end-to-end integration test suite (uses H2 in-memory MySQL mode):
```bash
cd backend
mvn test
```
Verify frontend TypeScript & production build:
```bash
cd frontend
npm run build
```

## 14. Demo Credentials (Seeded Pilot Accounts)
All seeded accounts use password **`ResQMeal@2026`**:
- **Donor**: `donor@resqmeal.org` (Grand Kitchen Catering)
- **NGO**: `ngo@resqmeal.org` (Hope Community Kitchen)
- **Courier**: `courier@resqmeal.org` (Paramveer Singh — `EV-VAN-01`)
- **Admin**: `admin@resqmeal.org` (City Administrator)

## 15. Future Improvements
- Physical ESP32/MQTT broker (Eclipse Mosquitto) integration for live hardware stations.
- Permissioned blockchain ledger (Polygon L2 / Hyperledger) for immutable ESG carbon-credit auditing.
- Computer-vision portion analytics on kitchen prep lines.
