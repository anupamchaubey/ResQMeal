export type UserRole = 'DONOR' | 'NGO' | 'COURIER' | 'ADMIN';
export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'SUSPENDED';
export type FoodCategory = 'COOKED_MEALS' | 'DAIRY' | 'MEAT_POULTRY' | 'BAKERY' | 'PRODUCE';
export type FreshnessTier = 'FRESH' | 'EARLY_SPOILAGE' | 'UNSAFE' | 'SPOILED';
export type BatchStatus =
  | 'LOGGED'
  | 'AVAILABLE_FOR_CLAIM'
  | 'CLAIMED'
  | 'IN_TRANSIT'
  | 'DELIVERED'
  | 'REJECTED_AT_DELIVERY'
  | 'DIVERTED_BIOWASTE';
export type WirelessProtocol = 'WIFI' | 'BLE_ZIGBEE' | 'LPWAN' | 'CELLULAR';
export type CalibrationStatus = 'HEALTHY' | 'DRIFT_WARNING' | 'NEEDS_CALIBRATION';

export interface AuthResponse {
  token: string;
  userId: number;
  email: string;
  fullName: string;
  role: UserRole;
  verificationStatus: VerificationStatus;
  organizationName: string;
  waiverAccepted?: boolean;
}

export interface MatchCandidate {
  matchId: number;
  ngoId: number;
  ngoName: string;
  utilityScore: number;
  distanceKm: number;
  notifiedTier: 'PRIMARY' | 'CASCADE';
  status: 'PENDING' | 'ACCEPTED' | 'EXPIRED' | 'DECLINED';
}

export interface SurplusBatch {
  id: number;
  batchCode: string;
  qrToken: string;
  donorId: number;
  donorName: string;
  donorAddress: string;
  title: string;
  foodCategory: FoodCategory;
  massKg: number;
  allergens?: string;
  dietaryTags?: string;
  prepTimestamp: string;
  status: BatchStatus;
  freshnessTier: FreshnessTier;
  rslHours: number;
  thermalExposureEb: number;
  claimedNgoId?: number;
  claimedNgoName?: string;
  claimedAt?: string;
  deliveredAt?: string;
  deliveredMassKg?: number;
  biowasteDestination?: string;
  createdAt: string;
  matches: MatchCandidate[];
}

export interface TaxReceipt {
  id: number;
  receiptNumber: string;
  batchId: number;
  batchCode: string;
  batchTitle: string;
  donorName: string;
  deliveredMassKg: number;
  estimatedValueUsd: number;
  co2eAvoidedKg: number;
  issuedAt: string;
}

export interface RouteStop {
  id: number;
  batchId: number;
  batchCode: string;
  batchTitle: string;
  qrToken: string;
  massKg: number;
  stopOrder: number;
  stopType: 'PICKUP' | 'DROPOFF';
  locationName: string;
  latitude: number;
  longitude: number;
  timeWindowStart: string;
  timeWindowEnd: string;
  estimatedArrival: string;
  actualArrival?: string;
  qrVerified: boolean;
  custodyStatus: 'PENDING' | 'COMPLETED' | 'SKIPPED';
}

export interface DeliveryRoute {
  id: number;
  routeCode: string;
  courierId: number;
  courierName: string;
  vehicleCode: string;
  coolerTempC: number;
  status: 'PLANNED' | 'ACTIVE' | 'COMPLETED' | 'CANCELLED';
  totalDistanceKm: number;
  estimatedDurationMin: number;
  solverAlgorithm: string;
  createdAt: string;
  completedAt?: string;
  stops: RouteStop[];
}

export interface KpiSummary {
  foodRecoveryRatePct: number;
  meanTimeToRescueMin: number;
  spoilageRejectionRatePct: number;
  netAvoidedGhgKg: number;
  netAvoidedGhgTonnes: number;
  totalBatchesLogged: number;
  totalBatchesDelivered: number;
  totalBatchesDivertedBiowaste: number;
  totalLoggedMassKg: number;
  totalDeliveredMassKg: number;
  totalTransitDistanceKm: number;
}

export interface CategoryForecast {
  category: FoodCategory;
  batchCount: number;
  totalSurplusKg: number;
  avgBatchMassKg: number;
  prepRecommendation: string;
}

export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  phone?: string;
  role: UserRole;
  verificationStatus: VerificationStatus;
  organizationName: string;
}

export interface IotStation {
  id: number;
  stationCode: string;
  donorName: string;
  hardwareModel: string;
  protocol: WirelessProtocol;
  calibrationStatus: CalibrationStatus;
  baselineNh3Ppm: number;
  baselineCh4Ppm: number;
  lastCalibratedAt?: string;
  lastHeartbeatAt?: string;
}

export interface AuditLog {
  id: number;
  actorUserId?: number;
  actorRole?: string;
  action: string;
  entityType: string;
  entityId?: number;
  details: string;
  createdAt: string;
}

export interface AdminOverview {
  kpis: KpiSummary;
  pendingUsers: UserSummary[];
  iotStations: IotStation[];
  recentAuditLogs: AuditLog[];
}
