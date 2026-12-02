# ResQMeal — Database Design Document

## 1. Overview
ResQMeal uses **MySQL 8** with **Hibernate ORM / Spring Data JPA**. The schema is normalized to 3NF, enforces referential integrity via foreign keys, uses `@Version` optimistic concurrency control on `surplus_batches` to prevent double-booking during Stage 3 NGO claims, and indexes high-frequency query columns (`status`, `batch_code`, `qr_token`, `recorded_at`, `created_at`).

---

## 2. Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o| DONOR_PROFILES : "has"
    USERS ||--o| NGO_PROFILES : "has"
    USERS ||--o| COURIER_VEHICLES : "operates"
    DONOR_PROFILES ||--o{ IOT_STATIONS : "owns"
    DONOR_PROFILES ||--o{ SURPLUS_BATCHES : "logs"
    IOT_STATIONS ||--o{ SURPLUS_BATCHES : "measures"
    NGO_PROFILES ||--o{ SURPLUS_BATCHES : "claims"
    SURPLUS_BATCHES ||--o{ TELEMETRY_READINGS : "records"
    IOT_STATIONS ||--o{ TELEMETRY_READINGS : "emits"
    SURPLUS_BATCHES ||--o{ BATCH_MATCHES : "scored_for"
    NGO_PROFILES ||--o{ BATCH_MATCHES : "receives"
    COURIER_VEHICLES ||--o{ DELIVERY_ROUTES : "assigned"
    DELIVERY_ROUTES ||--o{ ROUTE_STOPS : "contains"
    SURPLUS_BATCHES ||--o{ ROUTE_STOPS : "scheduled_in"
    SURPLUS_BATCHES ||--o| DELIVERY_FEEDBACK : "evaluated_by"
    SURPLUS_BATCHES ||--o| TAX_RECEIPTS : "generates"
    USERS ||--o{ AUDIT_LOGS : "triggers"
```

---

## 3. Table Specifications

### `users`
- **PK**: `id` (BIGINT AUTO_INCREMENT)
- **Unique**: `email`
- **Columns**: `email`, `password_hash` (BCrypt), `full_name`, `phone`, `role` (`DONOR`, `NGO`, `COURIER`, `ADMIN`), `verification_status` (`PENDING`, `VERIFIED`, `SUSPENDED`), `created_at`, `updated_at`.

### `donor_profiles`
- **PK**: `id`
- **FK**: `user_id` -> `users.id` (UNIQUE)
- **Columns**: `organization_name`, `business_type`, `address`, `latitude`, `longitude`, `waiver_accepted`, `waiver_accepted_at`.

### `ngo_profiles`
- **PK**: `id`
- **FK**: `user_id` -> `users.id` (UNIQUE)
- **Columns**: `organization_name`, `address`, `latitude`, `longitude`, `operating_start_hour`, `operating_end_hour`, `cold_storage_capacity_kg`, `available_capacity_kg`, `urgency_score`, `dietary_restrictions`, `excluded_allergens`.

### `courier_vehicles`
- **PK**: `id`
- **FK**: `user_id` -> `users.id` (UNIQUE)
- **Columns**: `vehicle_code` (UNIQUE), `vehicle_type`, `payload_capacity_kg`, `emission_intensity_kg_per_km`, `current_lat`, `current_lon`, `depot_lat`, `depot_lon`, `cooler_temp_c`, `available`.

### `iot_stations`
- **PK**: `id`
- **FK**: `donor_id` -> `donor_profiles.id`
- **Columns**: `station_code` (UNIQUE), `hardware_model`, `protocol` (`WIFI`, `BLE_ZIGBEE`, `LPWAN`, `CELLULAR`), `calibration_status` (`HEALTHY`, `DRIFT_WARNING`, `NEEDS_CALIBRATION`), `baseline_nh3_ppm`, `baseline_ch4_ppm`, `last_calibrated_at`, `last_heartbeat_at`.

### `surplus_batches`
- **PK**: `id`
- **Unique**: `batch_code`, `qr_token`
- **FKs**: `donor_id` -> `donor_profiles.id`, `station_id` -> `iot_stations.id`, `claimed_ngo_id` -> `ngo_profiles.id`
- **Optimistic Lock**: `version` (BIGINT)
- **Indexes**: `idx_batch_status` (`status`), `idx_batch_created` (`created_at`)
- **Columns**: `title`, `food_category`, `mass_kg`, `allergens`, `dietary_tags`, `prep_timestamp`, `status`, `freshness_tier`, `rsl_hours`, `thermal_exposure_eb`, `claimed_at`, `cascade_notified_at`, `delivered_at`, `delivered_mass_kg`, `biowaste_destination`.

### `telemetry_readings`
- **PK**: `id`
- **FKs**: `batch_id` -> `surplus_batches.id`, `station_id` -> `iot_stations.id`, `route_id` -> `delivery_routes.id`
- **Columns**: `source_type` (`STATION`, `COOLER_TRANSIT`), `temperature_c`, `humidity_pct`, `nh3_ppm`, `ch4_ppm`, `co2_ppm`, `weight_kg`, `protocol`, `thermal_breach`, `recorded_at`.

### `batch_matches`
- **PK**: `id`
- **FKs**: `batch_id` -> `surplus_batches.id`, `ngo_id` -> `ngo_profiles.id`
- **Columns**: `utility_score`, `distance_km`, `notified_tier` (`PRIMARY`, `CASCADE`), `status` (`PENDING`, `ACCEPTED`, `EXPIRED`, `DECLINED`), `created_at`.

### `delivery_routes` & `route_stops`
- `delivery_routes`: `id`, `route_code` (UNIQUE), `courier_id` -> `courier_vehicles.id`, `status`, `total_distance_km`, `estimated_duration_min`, `solver_algorithm`, `created_at`, `completed_at`.
- `route_stops`: `id`, `route_id` -> `delivery_routes.id`, `batch_id` -> `surplus_batches.id`, `stop_order`, `stop_type` (`PICKUP`, `DROPOFF`), `location_name`, `latitude`, `longitude`, `time_window_start`, `time_window_end`, `estimated_arrival`, `actual_arrival`, `qr_verified`, `custody_status`.

### `delivery_feedback`, `tax_receipts`, `audit_logs`
- `delivery_feedback`: `id`, `batch_id` (UNIQUE FK), `ngo_id` (FK), `quality_rating` (1-5), `accepted`, `rejection_reason`, `notes`, `created_at`.
- `tax_receipts`: `id`, `receipt_number` (UNIQUE), `batch_id` (UNIQUE FK), `donor_id` (FK), `delivered_mass_kg`, `estimated_value_usd`, `co2e_avoided_kg`, `issued_at`.
- `audit_logs`: `id`, `actor_user_id`, `actor_role`, `action`, `entity_type`, `entity_id`, `details`, `created_at`.
