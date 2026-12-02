# ResQMeal — Engineering Assumptions & Design Decisions

Where the source specification (*Smart Food Waste Management and Redistribution System Using Digital Technology*) is silent or leaves implementation details open, the following engineering decisions have been made and applied consistently across the codebase.

---

## 1. Authentication, Authorization & Onboarding
- **JWT + BCrypt**: Users authenticate via email and password hashed with BCrypt. Access tokens are signed with HMAC-SHA256 using an environment-injected secret (`JWT_SECRET`).
- **Four Roles**: `DONOR`, `NGO`, `COURIER`, `ADMIN`.
- **Credentialing (`verificationStatus`)**: New `DONOR` and `NGO` accounts start as `PENDING` (or `VERIFIED` for seeded pilot accounts) and can be approved/suspended by an `ADMIN` via the Admin Credentialing panel. Only `VERIFIED` NGOs participate in automated matching ($S_{ij}$).
- **Good Samaritan Liability Waiver**: Commercial Donors must accept the digital Good Samaritan waiver (`waiverAccepted = true`) before logging surplus batches.

## 2. Layer 1 & 2 IoT Telemetry & Sensor Drift
- **REST/JSON Ingestion + Built-in Simulator**: Since physical ESP32/MQ135 hardware is external to the software deployment, the backend exposes `/api/v1/telemetry/ingest` (accepting compact JSON payloads mirroring MQTT sensor messages) and the frontend provides an interactive **IoT Smart Station Simulator** for Donors and Admins.
- **Sensor Drift Detection**: Each registered IoT station tracks baseline variance and calibration status (`HEALTHY`, `DRIFT_WARNING`, `NEEDS_CALIBRATION`). Readings exceeding variance thresholds or spike limits trigger an automated hardware maintenance alert visible in the Admin Hardware Health dashboard.

## 3. Layer 3: RSL Estimation Engine (Arrhenius + Deterministic Scoring Model)
- **Arrhenius Cumulative Thermal Exposure ($E_b(t)$)**:
  - Computed from preparation time $t_0$ to evaluation time $t$ using $T_K = T(^\circ\text{C}) + 273.15$, universal gas constant $R = 8.314\text{ J/(mol}\cdot\text{K)}$, and food-category activation energy $E_a$ (e.g., Dairy/Meat: $65{,}000\text{ J/mol}$, Cooked Meals: $55{,}000\text{ J/mol}$, Bakery/Produce: $45{,}000\text{ J/mol}$).
- **Freshness Classification & Continuous $\hat{L}_b(t)$**:
  - Rather than requiring an external Python ML sidecar (which adds deployment complexity without a training dataset), we implement an interpretable, deterministic scoring model in Java combining $E_b(t)$, current temperature $T(t)$ (bacterial danger zone $5^\circ\text{C}\text{--}60^\circ\text{C}$), relative humidity $H(t)$, and gas/VOC concentrations ($NH_3, CH_4\text{ ppm}$).
  - Outputs $c_b \in \{\text{FRESH}, \text{EARLY\_SPOILAGE}, \text{UNSAFE}, \text{SPOILED}\}$ and continuous $\hat{L}_b(t)$ in hours.
  - Safety gate threshold: $L_{\min} = 2.0\text{ hours}$. Any batch with $c_b \neq \text{FRESH}$ or $\hat{L}_b(t) < 2.0\text{ h}$ is automatically transitioned to `DIVERTED_BIOWASTE`.

## 4. Layer 3: Multi-Criteria Geospatial Matching ($S_{ij}$) & Concurrency
- **Distance Metric ($d_{ij}$)**: Computed via Haversine great-circle distance (km) between donor $(lat_i, lon_i)$ and NGO $(lat_j, lon_j)$, bounded by $d_{\max} = 25.0\text{ km}$.
- **Utility Weights**: Default weights $(w_1, w_2, w_3, w_4) = (0.35, 0.25, 0.25, 0.15)$ summing to $1.0$, configurable via application properties.
- **Optimistic Concurrency Locking**: `SurplusBatch` uses JPA `@Version`. When an NGO accepts a batch, a database transaction verifies `status == AVAILABLE_FOR_CLAIM` and increments `@Version`; concurrent claims receive HTTP `409 Conflict`.
- **5-Minute Cascade**: A scheduled Spring task checks `AVAILABLE_FOR_CLAIM` batches whose primary notification window has elapsed (> 5 minutes) and cascades alerts to secondary eligible NGOs.

## 5. Layer 3: VRPTW Dispatch Solver (ALNS Heuristic)
- **Graph & Cost**: Nodes $V = \{0\} \cup P \cup D$ using Haversine distance $c_{uv}$ and estimated urban travel time $t_{uv}$ (assuming $30\text{ km/h}$ average urban speed + $5\text{ min}$ service time per stop).
- **ALNS Metaheuristic**: Implemented in `VrptwSolverService` using initial greedy time-window insertion followed by destroy-and-repair iterations (Shaw/random removal + regret/best insertion) respecting vehicle payload capacity $Q_k$ and freshness deadline $\min(b_u, t_{0,u} + \hat{L}_u)$.
- **Transit Cold-Chain**: During `IN_TRANSIT`, courier/cooler telemetry updates check against $T > 8^\circ\text{C}$ (for chilled items); breaches log a `THERMAL_BREACH` alert and notify both Courier and NGO.

## 6. KPIs & Environmental Factors ($\Delta\text{GHG}$)
- **Landfill Emission Factors ($\gamma_{\text{cat}}$)** in $\text{kg CO}_2\text{e/kg}$: Meat/Poultry `4.5`, Dairy `3.2`, Cooked Meals `2.8`, Bakery `1.4`, Produce `1.2`.
- **Vehicle Emission Intensity ($\varepsilon_k$)**: Default `0.21 kg CO2e/km` (light refrigerated van) or `0.05 kg CO2e/km` (electric cargo bike/EV).
- **KPI Aggregation**: Calculated dynamically from persisted database records (`SurplusBatch`, `DeliveryRoute`, `DeliveryFeedback`) so metrics update in real time as workflows execute.
