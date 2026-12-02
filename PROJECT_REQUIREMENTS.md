# ResQMeal — Project Requirements Document

**Source of Truth:** *Smart Food Waste Management and Redistribution System Using Digital Technology* (Paramveer Singh, Anupam Chaubey, Dr. Anjaneyulu Kunchala, Galgotias University).

---

## 1. Project Introduction & Problem Statement

Modern urban food distribution networks discard vast quantities of safe, consumable food daily across hospitality venues (290 Mt/yr), retail supermarkets (131 Mt/yr), and households (631 Mt/yr), totaling 1.05 billion tonnes globally (UNEP 2024), while 783 million people experience severe food scarcity and organic landfill waste contributes 8–10% of global greenhouse gas (GHG) emissions.

Existing charitable recovery initiatives rely on informal phone calls, ad-hoc messaging, and manual spreadsheets. This causes coordination lags, breaks cold-chain continuity, and accelerates microbial spoilage before meals reach recipients.

---

## 2. Project Objectives

1. Replace reactive, manual food-rescue workflows with an automated, verifiable digital redistribution platform.
2. Integrate objective IoT freshness telemetry (weight, temperature, humidity, spoilage gases NH3/CH4/CO2, batch QR/RFID) with predictive Remaining Shelf Life (RSL) gating.
3. Enforce the circular bioeconomy food-recovery hierarchy: route verified `Fresh` batches ($\hat{L}_b(t) \ge L_{\min}$) to human consumption and divert `Early Spoilage` / `Unsafe` / `Spoiled` batches to composting or anaerobic digestion.
4. Pair commercial donors with eligible NGOs/shelters using multi-criteria geospatial utility scoring ($S_{ij}$) and optimistic concurrency locking.
5. Optimize multi-stop refrigerated pickups and deliveries via a Vehicle Routing Problem with Time Windows (VRPTW) solver using an Adaptive Large Neighborhood Search (ALNS) heuristic.
6. Maintain tamper-evident chain-of-custody records, Good Samaritan liability waivers, automated tax-deduction receipts, and quantitative ESG/KPI dashboards (FRR, MTTR, SRR, $\Delta\text{GHG}$).

---

## 3. Categorized Requirements

### 3.1 Explicit Requirements (Directly Specified in Source Document)

| ID | Category | Requirement |
|----|----------|-------------|
| EX-01 | Architecture | Modular 4-tier architecture: (1) Sensing & Data Acquisition, (2) Network & Communication, (3) Intelligent Processing & Matching, (4) Application & Stakeholder Services. |
| EX-02 | Sensing | Support batch telemetry for weight ($\pm 5\text{ g}$), temperature ($-40^\circ\text{C}$ to $125^\circ\text{C}$), relative humidity ($0\text{--}100\%$), gas/VOC concentrations ($NH_3, CH_4, CO_2$), and QR/RFID batch identity with allergen tags and prep timestamp. |
| EX-03 | RSL Engine | Compute Arrhenius cumulative thermal exposure $E_b(t) = \int_{t_0}^{t} \exp(-E_a / (R \cdot T_K(\tau)))\,d\tau$ and classify freshness tier $c_b \in \{\text{Fresh}, \text{Early Spoilage}, \text{Unsafe}, \text{Spoiled}\}$ with continuous $\hat{L}_b(t)$ in hours. |
| EX-04 | Safety Gate | Restrict human redistribution strictly to `Fresh` batches with $\hat{L}_b(t) \ge L_{\min}$ (default $L_{\min} = 2.0\text{ h}$) and verify temperature outside bacterial danger zone ($5^\circ\text{C}\text{--}60^\circ\text{C}$); divert non-compliant batches to bio-waste/composting. |
| EX-05 | Matching | Filter NGOs by allergen compatibility, dietary prerequisites, and refrigerated storage capacity; rank via $S_{ij} = w_1(1 - d_{ij}/d_{\max}) + w_2(C_j^{\text{avail}}/C_j^{\text{cap}}) + w_3 U_j + w_4 A_{ij}$ with $\sum w_k = 1$. |
| EX-06 | Concurrency | Prevent double-booking of surplus batches using optimistic concurrency locking when an NGO claims a batch; cascade unclaimed listings after a 5-minute timeout. |
| EX-07 | VRPTW Dispatch | Solve multi-stop pickup-and-delivery routing minimizing $\sum (\alpha c_{uv} + \beta t_{uv})x_{uv}^k$ subject to single-visit, vehicle capacity $Q_k$, and freshness deadline $a_u \le \tau_u^k \le \min(b_u, t_{0,u} + \hat{L}_u)$ via ALNS metaheuristic. |
| EX-08 | Custody & Cold-Chain | QR-verified custody handoffs at Stage 4 pickup and Stage 5 delivery; continuous transit temperature monitoring with thermal breach alerts. |
| EX-09 | Stakeholder Roles | Support 4 distinct roles: Commercial Donors, NGOs & Shelters, Couriers/Volunteers, System Administrators. |
| EX-10 | Donor Features | Surplus logging, Good Samaritan digital liability waiver, instant pass/compost badge, automated charitable tax-receipt generation, kitchen overproduction analytics. |
| EX-11 | NGO Features | Real-time surplus alerts (category, mass, allergens, $\hat{L}_b(t)$), instant claim controls, live courier tracking, post-delivery quality rating (updates $A_{ij}$ and SRR). |
| EX-12 | Courier Features | Ordered dynamic route stops, thermal breach warnings, QR custody scan at pickup and drop-off, GPS/cooler telemetry updates. |
| EX-13 | Admin Features | Regulatory audit logs, donor/NGO credentialing, IoT hardware/sensor drift health monitoring, city-wide sustainability & KPI dashboards. |
| EX-14 | KPIs | Compute and display Food Recovery Rate (FRR $\ge 85\%$), Mean Time-to-Rescue (MTTR $\le 45\text{ min}$), Spoilage Rejection Rate (SRR $< 2\%$), and Net Avoided GHG Emissions ($\Delta\text{GHG} > 1.8\text{ t/mo}$). |
| EX-15 | Security & Privacy | JWT authentication with Role-Based Access Control (RBAC), encrypted passwords, anonymized public ESG metrics. |

### 3.2 Implied Requirements (Necessary for Described Functionality)

| ID | Requirement | Rationale |
|----|-------------|-----------|
| IM-01 | User registration, login, and JWT refresh/session management | Required for multi-role RBAC across web portals. |
| IM-02 | Persistent relational database schema with transactional integrity | Required for batch state machine, optimistic locking (`@Version`), audit logs, and KPI aggregation. |
| IM-03 | IoT Telemetry Ingestion API + Interactive IoT Station Simulator | Physical ESP32/MQ135 hardware is external; an authenticated ingestion endpoint + built-in UI simulator enables end-to-end testing and demonstration of Stages 1–2 and sensor drift alerts. |
| IM-04 | Real-time/polling notification feed for NGOs, Couriers, and Donors | Required for Stage 3 alerts, 5-minute cascade, and Stage 4 thermal breach warnings. |
| IM-05 | Batch state machine with strict transition validation | Prevents invalid transitions (e.g., claiming a `DIVERTED_BIOWASTE` or already `DELIVERED` batch). |
| IM-06 | Centralized exception handling and Bean Validation | Ensures clean API error contracts and data integrity. |

### 3.3 Missing Requirements (Needed for a Complete Production-Ready Application)

| ID | Requirement | Decision |
|----|-------------|----------|
| MS-01 | Concrete database schema & ER design | Normalized MySQL 8 schema documented in `DATABASE_DESIGN.md`. |
| MS-02 | Concrete REST API specification & OpenAPI/Swagger | Documented in `API_DOCUMENTATION.md` and served via `springdoc-openapi`. |
| MS-03 | Seeded demo data for urban pilot scenario | Pre-seed realistic donors, NGOs, couriers, vehicles, sensors, and sample batches so KPIs, matching, and VRPTW work immediately on startup. |
| MS-04 | Dockerized deployment | Multi-container `docker-compose.yml` (MySQL 8, Spring Boot backend, React/Nginx frontend). |
| MS-05 | Automated test suite | JUnit 5 + Mockito + MockMvc tests covering RSL math, matching utility, VRPTW solver, optimistic locking, auth, and end-to-end workflows. |

### 3.4 Optional Enhancements (Value-Add Within Scope)

| ID | Enhancement |
|----|-------------|
| OP-01 | Printable / downloadable charitable tax-credit receipt view for Donors. |
| OP-02 | Interactive geospatial map/canvas visualization of VRPTW routes and donor-NGO matching in the UI. |
| OP-03 | Public anonymized ESG impact page showcasing city-wide FRR, MTTR, SRR, and $\Delta\text{GHG}$ without exposing donor identities. |
