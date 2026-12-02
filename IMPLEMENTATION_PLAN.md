# ResQMeal — Implementation Plan

## Phase 1: Requirement Analysis (Completed)
- Analyzed the source specification (*Smart Food Waste Management and Redistribution System Using Digital Technology*).
- Produced `PROJECT_REQUIREMENTS.md` and `ASSUMPTIONS.md`.

## Phase 2: Architecture & Database Design
- Design normalized MySQL 8 schema (`DATABASE_DESIGN.md`) with Mermaid ER diagram.
- Design RESTful API contracts (`API_DOCUMENTATION.md`) across Auth, Donor, Telemetry/RSL, NGO Matching, VRPTW Dispatch, Custody/Feedback, Admin, and KPI modules.

## Phase 3: Backend Development (`backend/`)
- Initialize Maven Spring Boot 3.5.x project (Java 21 target, Spring Web, Data JPA, Security, Validation, Actuator, springdoc-openapi, JJWT, MySQL Connector, H2 for isolated unit/integration tests).
- Implement package structure:
  - `config`, `controller`, `dto`, `entity`, `enums`, `exception`, `mapper`, `repository`, `security`, `service`, `validation`
- Implement core engines:
  - `RslEstimationService` (Arrhenius integral + danger-zone + gas/VOC scoring)
  - `MatchingService` ($S_{ij}$ multi-criteria utility scoring + optimistic locking + 5-min cascade)
  - `VrptwSolverService` (ALNS metaheuristic for time-windowed pickup/delivery routes)
  - `KpiService` (FRR, MTTR, SRR, $\Delta\text{GHG}$ + kitchen demand forecasting)
  - `TaxReceiptService` & `AuditLogService`
- Seed realistic urban pilot dataset (`DataSeeder`) on startup if database is empty.

## Phase 4: Frontend Development (`frontend/`)
- Initialize React + TypeScript + Vite + Tailwind CSS + React Router + Axios + Lucide Icons.
- Build unified design system with dark/light clean enterprise aesthetics, responsive sidebar/topbar navigation, toast notifications, loading/empty/error states, and confirmation modals.
- Implement role-tailored portals:
  - **Public / Auth**: Landing & Anonymized ESG Impact Overview, Login, Multi-role Registration.
  - **Donor Portal**: Surplus Logging + Interactive IoT Station Simulator, Good Samaritan Waiver, Batch History & Safety Badges, Tax Receipts, Kitchen Overproduction Analytics.
  - **NGO Portal**: Live Matched Surplus Feed ($S_{ij}$ score, $\hat{L}_b(t)$, allergens), One-Click Claim (optimistic lock), Live Courier Tracking, Delivery Quality Rating.
  - **Courier Portal**: VRPTW Optimized Route Stops, QR Custody Scanner/Verifier (Pickup & Delivery), Live Cooler Temperature Telemetry & Breach Alerts.
  - **Admin Portal**: City-Wide KPI Dashboard (FRR, MTTR, SRR, $\Delta\text{GHG}$), Stakeholder Credentialing, IoT Sensor Health & Drift Alerts, Regulatory Audit Logs.

## Phase 5: Integration
- Configure CORS, JWT interceptor, Axios client, and Vite proxy / Nginx reverse proxy.
- Verify end-to-end 5-stage lifecycle across all 4 roles against live database.

## Phase 6: Testing & QA
- Backend JUnit 5 tests: RSL math, safety gate, $S_{ij}$ matching, optimistic lock conflict, VRPTW ALNS solver, auth/RBAC, validation, and full 5-stage workflow integration test.
- Frontend production build verification (`npm run build`) and live UI/API verification.

## Phase 7: Docker & Documentation
- Create `backend/Dockerfile`, `frontend/Dockerfile` (with Nginx), `docker-compose.yml` (MySQL 8 with healthcheck, backend, frontend), `.env.example`, `.dockerignore`.
- Complete `README.md`, `DATABASE_DESIGN.md`, `API_DOCUMENTATION.md`.

## Phase 8: Final Verification
- Run backend test suite (`mvn test`), build frontend, verify Docker Compose startup and end-to-end health.
