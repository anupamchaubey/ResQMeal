import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, Clock, Cpu, Leaf, ShieldAlert, Truck, ArrowRight } from 'lucide-react';
import apiClient from '../api/client';
import { KpiSummary } from '../types';
import { useAuth } from '../context/AuthContext';

export const LandingPage: React.FC = () => {
  const { user } = useAuth();
  const [kpi, setKpi] = useState<KpiSummary | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiClient
      .get<KpiSummary>('/kpi/public')
      .then((res) => setKpi(res.data))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const roleHome =
    user?.role === 'DONOR'
      ? '/donor'
      : user?.role === 'NGO'
      ? '/ngo'
      : user?.role === 'COURIER'
      ? '/courier'
      : user?.role === 'ADMIN'
      ? '/admin'
      : '/login';

  return (
    <div className="space-y-8">
      {/* Hero */}
      <section className="rounded-2xl bg-gradient-to-br from-emerald-900 via-emerald-800 to-teal-900 text-white p-8 sm:p-10 shadow-lg">
        <div className="max-w-3xl space-y-4">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-emerald-700/60 text-emerald-100 text-xs font-semibold uppercase tracking-wider">
            4-Tier Smart Food Rescue Architecture
          </div>
          <h1 className="text-3xl sm:text-4xl font-extrabold tracking-tight">
            IoT-Verified Surplus Recovery &amp; Time-Windowed Redistribution
          </h1>
          <p className="text-emerald-100 text-base sm:text-lg leading-relaxed">
            ResQMeal unites multi-sensor freshness telemetry, Arrhenius Remaining Shelf-Life (RSL) gating,
            multi-criteria geospatial NGO matching, and ALNS vehicle routing to rescue edible meals before spoilage.
          </p>
          <div className="pt-2 flex flex-wrap gap-3">
            <Link
              to={roleHome}
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white text-emerald-900 font-semibold text-sm hover:bg-emerald-50 transition"
            >
              {user ? `Open ${user.role} Workspace` : 'Launch Pilot Portal'}
              <ArrowRight className="w-4 h-4" />
            </Link>
          </div>
        </div>
      </section>

      {/* Anonymized Public ESG KPIs */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-xl font-bold text-slate-900">City-Wide Anonymized ESG &amp; Rescue KPIs</h2>
            <p className="text-sm text-slate-500">Live aggregated metrics without exposing individual donor identities</p>
          </div>
        </div>

        {loading ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            {[1, 2, 3, 4].map((i) => (
              <div key={i} className="h-28 rounded-xl bg-white border border-slate-200 animate-pulse p-5" />
            ))}
          </div>
        ) : kpi ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="rounded-xl bg-white border border-slate-200 p-5 shadow-sm">
              <div className="flex items-center justify-between text-slate-500 text-xs font-semibold uppercase">
                Food Recovery Rate (FRR)
                <Activity className="w-4 h-4 text-emerald-600" />
              </div>
              <div className="mt-2 text-3xl font-bold text-slate-900">{kpi.foodRecoveryRatePct}%</div>
              <div className="mt-1 text-xs text-emerald-700">Pilot Target: &ge; 85% ({kpi.totalDeliveredMassKg} / {kpi.totalLoggedMassKg} kg)</div>
            </div>

            <div className="rounded-xl bg-white border border-slate-200 p-5 shadow-sm">
              <div className="flex items-center justify-between text-slate-500 text-xs font-semibold uppercase">
                Mean Time-to-Rescue
                <Clock className="w-4 h-4 text-sky-600" />
              </div>
              <div className="mt-2 text-3xl font-bold text-slate-900">{kpi.meanTimeToRescueMin} min</div>
              <div className="mt-1 text-xs text-slate-500">Pilot Target: &le; 45 min (Stage 1 &rarr; 5)</div>
            </div>

            <div className="rounded-xl bg-white border border-slate-200 p-5 shadow-sm">
              <div className="flex items-center justify-between text-slate-500 text-xs font-semibold uppercase">
                Spoilage Rejection (SRR)
                <ShieldAlert className="w-4 h-4 text-amber-600" />
              </div>
              <div className="mt-2 text-3xl font-bold text-slate-900">{kpi.spoilageRejectionRatePct}%</div>
              <div className="mt-1 text-xs text-slate-500">Pilot Target: &lt; 2% ({kpi.totalBatchesDivertedBiowaste} diverted to bio-waste)</div>
            </div>

            <div className="rounded-xl bg-white border border-slate-200 p-5 shadow-sm">
              <div className="flex items-center justify-between text-slate-500 text-xs font-semibold uppercase">
                Net Avoided GHG (&Delta;GHG)
                <Leaf className="w-4 h-4 text-emerald-600" />
              </div>
              <div className="mt-2 text-3xl font-bold text-slate-900">{kpi.netAvoidedGhgKg} kg</div>
              <div className="mt-1 text-xs text-slate-500">CO&#8322;e abated net of {kpi.totalTransitDistanceKm} km transit</div>
            </div>
          </div>
        ) : (
          <div className="rounded-xl bg-white border border-slate-200 p-6 text-sm text-slate-500">
            Unable to load live KPI metrics. Ensure the backend API is running.
          </div>
        )}
      </section>

      {/* 4-Tier Architecture Summary */}
      <section className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {[
          {
            icon: Cpu,
            title: '1. Sensing & Acquisition',
            desc: 'Load cells (HX711), DS18B20/SHT31 thermal-humidity probes, MQ135/MQ4 VOC eNose & QR/RFID tags.',
          },
          {
            icon: Activity,
            title: '2. Hybrid Telemetry',
            desc: 'BLE/Zigbee indoor mesh, Wi-Fi kitchen uplinks, LoRaWAN depots, and 4G/5G live fleet cooler alerts.',
          },
          {
            icon: ShieldAlert,
            title: '3. RSL & VRPTW Cloud',
            desc: 'Arrhenius thermal exposure E_b(t), S_ij multi-criteria NGO ranking, optimistic locking & ALNS routing.',
          },
          {
            icon: Truck,
            title: '4. Stakeholder Portals',
            desc: 'Dedicated workflows for Commercial Donors, Shelters/NGOs, Couriers, and City Administrators.',
          },
        ].map((card) => {
          const Icon = card.icon;
          return (
            <div key={card.title} className="rounded-xl bg-white border border-slate-200 p-5 space-y-2">
              <div className="w-9 h-9 rounded-lg bg-emerald-50 text-emerald-700 flex items-center justify-center">
                <Icon className="w-5 h-5" />
              </div>
              <h3 className="font-bold text-slate-900 text-sm">{card.title}</h3>
              <p className="text-xs text-slate-600 leading-relaxed">{card.desc}</p>
            </div>
          );
        })}
      </section>
    </div>
  );
};
