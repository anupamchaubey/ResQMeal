import React, { useEffect, useState } from 'react';
import {
  Cpu,
  FileText,
  PackagePlus,
  QrCode,
  ShieldCheck,
  TrendingDown,
  AlertTriangle,
} from 'lucide-react';
import apiClient from '../api/client';
import { useAuth } from '../context/AuthContext';
import { CategoryForecast, FoodCategory, SurplusBatch, TaxReceipt, WirelessProtocol } from '../types';
import { BatchStatusBadge, FreshnessBadge } from '../components/StatusBadge';

export const DonorDashboard: React.FC = () => {
  const { user, markWaiverAccepted } = useAuth();
  const [batches, setBatches] = useState<SurplusBatch[]>([]);
  const [receipts, setReceipts] = useState<TaxReceipt[]>([]);
  const [forecasts, setForecasts] = useState<CategoryForecast[]>([]);
  const [tab, setTab] = useState<'batches' | 'receipts' | 'forecast'>('batches');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [toast, setToast] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);

  // Stage 1 Form + IoT Station Simulator state
  const [title, setTitle] = useState('');
  const [foodCategory, setFoodCategory] = useState<FoodCategory>('COOKED_MEALS');
  const [massKg, setMassKg] = useState(18);
  const [allergens, setAllergens] = useState('dairy');
  const [dietaryTags, setDietaryTags] = useState('vegetarian');
  const [hoursAgo, setHoursAgo] = useState(0.5);
  const [stationCode, setStationCode] = useState('STN-GK-01');
  const [temperatureC, setTemperatureC] = useState(3.8);
  const [humidityPct, setHumidityPct] = useState(55);
  const [nh3Ppm, setNh3Ppm] = useState(2.0);
  const [ch4Ppm, setCh4Ppm] = useState(3.0);
  const [protocol, setProtocol] = useState<WirelessProtocol>('WIFI');

  const fetchAll = async () => {
    setLoading(true);
    try {
      const [bRes, rRes, fRes] = await Promise.all([
        apiClient.get<SurplusBatch[]>('/batches/donor/my'),
        apiClient.get<TaxReceipt[]>('/batches/donor/receipts'),
        apiClient.get<CategoryForecast[]>('/kpi/forecast/donor'),
      ]);
      setBatches(bRes.data);
      setReceipts(rRes.data);
      setForecasts(fRes.data);
    } catch {
      setToast({ type: 'err', msg: 'Failed to load donor data.' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAll();
  }, []);

  const handleAcceptWaiver = async () => {
    try {
      await apiClient.post('/auth/donor/waiver');
      markWaiverAccepted();
      setToast({ type: 'ok', msg: 'Good Samaritan digital liability waiver accepted.' });
    } catch {
      setToast({ type: 'err', msg: 'Could not accept waiver.' });
    }
  };

  const applyIotPreset = (preset: 'fresh' | 'danger' | 'spoiled') => {
    if (preset === 'fresh') {
      setTemperatureC(3.8);
      setHumidityPct(52);
      setNh3Ppm(2.0);
      setCh4Ppm(3.0);
      setHoursAgo(0.5);
    } else if (preset === 'danger') {
      setTemperatureC(18.5);
      setHumidityPct(72);
      setNh3Ppm(6.5);
      setCh4Ppm(8.0);
      setHoursAgo(2.5);
    } else {
      setTemperatureC(24.0);
      setHumidityPct(82);
      setNh3Ppm(28.0);
      setCh4Ppm(34.0);
      setHoursAgo(5.0);
    }
  };

  const handleLogSurplus = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setToast(null);
    try {
      const prepTimestamp = new Date(Date.now() - hoursAgo * 3600 * 1000).toISOString();
      const { data } = await apiClient.post<SurplusBatch>('/batches', {
        title,
        foodCategory,
        massKg: Number(massKg),
        allergens,
        dietaryTags,
        prepTimestamp,
        stationCode,
        temperatureC: Number(temperatureC),
        humidityPct: Number(humidityPct),
        nh3Ppm: Number(nh3Ppm),
        ch4Ppm: Number(ch4Ppm),
        protocol,
      });
      setTitle('');
      setToast({
        type: data.status === 'AVAILABLE_FOR_CLAIM' ? 'ok' : 'err',
        msg:
          data.status === 'AVAILABLE_FOR_CLAIM'
            ? `Batch ${data.batchCode} cleared RSL gate (${data.rslHours} h) and matched with ${data.matches.length} NGO(s)!`
            : `Batch ${data.batchCode} flagged ${data.freshnessTier} (RSL ${data.rslHours} h) and diverted to bio-waste.`,
      });
      await fetchAll();
    } catch (err: any) {
      setToast({ type: 'err', msg: err.response?.data?.message || 'Failed to log surplus batch.' });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Commercial Donor Workspace</h1>
          <p className="text-sm text-slate-500">
            Stage 1–2 IoT Surplus Capture, RSL Safety Gating, Tax Receipts &amp; Kitchen Analytics
          </p>
        </div>
      </div>

      {user?.waiverAccepted === false && (
        <div className="rounded-xl bg-amber-50 border border-amber-200 p-4 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-start gap-3">
            <AlertTriangle className="w-5 h-5 text-amber-600 mt-0.5" />
            <div>
              <h3 className="text-sm font-bold text-amber-900">Good Samaritan Liability Waiver Required</h3>
              <p className="text-xs text-amber-800">
                Accept the digital food-donation liability waiver to enable Stage 1 surplus logging.
              </p>
            </div>
          </div>
          <button
            onClick={handleAcceptWaiver}
            className="px-4 py-2 rounded-lg bg-amber-600 text-white text-xs font-semibold hover:bg-amber-700"
          >
            Accept Digital Waiver
          </button>
        </div>
      )}

      {toast && (
        <div
          className={`p-3.5 rounded-xl border text-sm font-medium ${
            toast.type === 'ok'
              ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
              : 'bg-amber-50 border-amber-200 text-amber-900'
          }`}
        >
          {toast.msg}
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Stage 1 Surplus + IoT Simulator Form */}
        <div className="lg:col-span-5 bg-white rounded-2xl border border-slate-200 p-5 shadow-sm space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-bold text-slate-900 flex items-center gap-2">
              <PackagePlus className="w-5 h-5 text-emerald-600" />
              Log Surplus &amp; IoT Station
            </h2>
            <div className="flex gap-1">
              <button type="button" onClick={() => applyIotPreset('fresh')} className="px-2 py-1 text-[11px] rounded bg-emerald-50 text-emerald-700 font-semibold hover:bg-emerald-100">Fresh</button>
              <button type="button" onClick={() => applyIotPreset('danger')} className="px-2 py-1 text-[11px] rounded bg-orange-50 text-orange-700 font-semibold hover:bg-orange-100">Danger</button>
              <button type="button" onClick={() => applyIotPreset('spoiled')} className="px-2 py-1 text-[11px] rounded bg-rose-50 text-rose-700 font-semibold hover:bg-rose-100">Spoiled</button>
            </div>
          </div>

          <form onSubmit={handleLogSurplus} className="space-y-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Meal / Batch Title</label>
              <input
                type="text"
                required
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="e.g., Chilled Paneer Makhani & Rice Trays"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Food Category</label>
                <select
                  value={foodCategory}
                  onChange={(e) => setFoodCategory(e.target.value as FoodCategory)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                >
                  <option value="COOKED_MEALS">Cooked Meals</option>
                  <option value="DAIRY">Dairy</option>
                  <option value="MEAT_POULTRY">Meat / Poultry</option>
                  <option value="BAKERY">Bakery</option>
                  <option value="PRODUCE">Produce</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Load Cell Mass (kg)</label>
                <input
                  type="number"
                  step="0.5"
                  min="0.5"
                  required
                  value={massKg}
                  onChange={(e) => setMassKg(Number(e.target.value))}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Allergens (CSV)</label>
                <input
                  type="text"
                  value={allergens}
                  onChange={(e) => setAllergens(e.target.value)}
                  placeholder="dairy, gluten"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Prepared (hours ago)</label>
                <input
                  type="number"
                  step="0.5"
                  min="0"
                  value={hoursAgo}
                  onChange={(e) => setHoursAgo(Number(e.target.value))}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            {/* IoT Station Telemetry Panel */}
            <div className="rounded-xl bg-slate-50 border border-slate-200 p-3 space-y-2.5">
              <div className="flex items-center justify-between text-xs font-bold text-slate-700">
                <span className="flex items-center gap-1.5">
                  <Cpu className="w-4 h-4 text-sky-600" />
                  Layer 1 IoT Sensor Readings
                </span>
                <select
                  value={protocol}
                  onChange={(e) => setProtocol(e.target.value as WirelessProtocol)}
                  className="rounded border border-slate-300 px-2 py-0.5 text-[11px] bg-white"
                >
                  <option value="WIFI">Wi-Fi (802.11)</option>
                  <option value="BLE_ZIGBEE">BLE / Zigbee</option>
                  <option value="LPWAN">LoRaWAN</option>
                </select>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="block text-[11px] text-slate-600">Temp (°C) [DS18B20]</label>
                  <input type="number" step="0.1" value={temperatureC} onChange={(e) => setTemperatureC(Number(e.target.value))} className="w-full rounded border border-slate-300 px-2 py-1 text-xs bg-white" />
                </div>
                <div>
                  <label className="block text-[11px] text-slate-600">Humidity (%RH) [DHT22]</label>
                  <input type="number" step="1" value={humidityPct} onChange={(e) => setHumidityPct(Number(e.target.value))} className="w-full rounded border border-slate-300 px-2 py-1 text-xs bg-white" />
                </div>
                <div>
                  <label className="block text-[11px] text-slate-600">NH&#8323; (ppm) [MQ135]</label>
                  <input type="number" step="0.5" value={nh3Ppm} onChange={(e) => setNh3Ppm(Number(e.target.value))} className="w-full rounded border border-slate-300 px-2 py-1 text-xs bg-white" />
                </div>
                <div>
                  <label className="block text-[11px] text-slate-600">CH&#8324; (ppm) [MQ4]</label>
                  <input type="number" step="0.5" value={ch4Ppm} onChange={(e) => setCh4Ppm(Number(e.target.value))} className="w-full rounded border border-slate-300 px-2 py-1 text-xs bg-white" />
                </div>
              </div>
              <div>
                <label className="block text-[11px] text-slate-600">Station ID</label>
                <input type="text" value={stationCode} onChange={(e) => setStationCode(e.target.value)} className="w-full rounded border border-slate-300 px-2 py-1 text-xs bg-white" />
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting || user?.waiverAccepted === false}
              className="w-full py-2.5 rounded-xl bg-emerald-600 text-white font-semibold text-sm hover:bg-emerald-700 disabled:opacity-50 transition"
            >
              {submitting ? 'Running RSL Safety Gate...' : 'Submit Batch & Run RSL Gate'}
            </button>
          </form>
        </div>

        {/* Right Panel: Batches, Tax Receipts, Demand Forecast */}
        <div className="lg:col-span-7 space-y-4">
          <div className="flex gap-2 border-b border-slate-200 pb-2">
            <button
              onClick={() => setTab('batches')}
              className={`px-3.5 py-1.5 rounded-lg text-sm font-semibold transition ${tab === 'batches' ? 'bg-emerald-600 text-white' : 'text-slate-600 hover:bg-slate-100'}`}
            >
              Surplus Batches ({batches.length})
            </button>
            <button
              onClick={() => setTab('receipts')}
              className={`px-3.5 py-1.5 rounded-lg text-sm font-semibold transition flex items-center gap-1.5 ${tab === 'receipts' ? 'bg-emerald-600 text-white' : 'text-slate-600 hover:bg-slate-100'}`}
            >
              <FileText className="w-4 h-4" />
              Tax Receipts ({receipts.length})
            </button>
            <button
              onClick={() => setTab('forecast')}
              className={`px-3.5 py-1.5 rounded-lg text-sm font-semibold transition flex items-center gap-1.5 ${tab === 'forecast' ? 'bg-emerald-600 text-white' : 'text-slate-600 hover:bg-slate-100'}`}
            >
              <TrendingDown className="w-4 h-4" />
              Prep Analytics
            </button>
          </div>

          {loading ? (
            <div className="h-48 rounded-2xl bg-white border border-slate-200 animate-pulse" />
          ) : tab === 'batches' ? (
            batches.length === 0 ? (
              <div className="rounded-2xl bg-white border border-slate-200 p-8 text-center text-sm text-slate-500">
                No surplus batches logged yet. Use the form on the left to log your first batch.
              </div>
            ) : (
              <div className="space-y-3">
                {batches.map((b) => (
                  <div key={b.id} className="rounded-xl bg-white border border-slate-200 p-4 shadow-sm space-y-2">
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div>
                        <div className="flex items-center gap-2">
                          <span className="font-bold text-slate-900">{b.title}</span>
                          <span className="text-xs font-mono text-slate-500">{b.batchCode}</span>
                        </div>
                        <p className="text-xs text-slate-500 mt-0.5">
                          {b.foodCategory.replace('_', ' ')} &bull; {b.massKg} kg &bull; RSL: <strong>{b.rslHours} h</strong>
                          {b.claimedNgoName && ` • Claimed by ${b.claimedNgoName}`}
                        </p>
                      </div>
                      <div className="flex items-center gap-2">
                        <FreshnessBadge tier={b.freshnessTier} />
                        <BatchStatusBadge status={b.status} />
                      </div>
                    </div>

                    <div className="flex flex-wrap items-center justify-between pt-2 border-t border-slate-100 text-xs text-slate-600">
                      <span className="flex items-center gap-1 font-mono bg-slate-100 px-2 py-0.5 rounded">
                        <QrCode className="w-3.5 h-3.5 text-slate-500" />
                        {b.qrToken}
                      </span>
                      {b.biowasteDestination ? (
                        <span className="text-amber-800 font-medium">Diverted &rarr; {b.biowasteDestination}</span>
                      ) : (
                        <span>Matched NGOs: {b.matches.length}</span>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )
          ) : tab === 'receipts' ? (
            receipts.length === 0 ? (
              <div className="rounded-2xl bg-white border border-slate-200 p-8 text-center text-sm text-slate-500">
                Tax-credit receipts are issued automatically upon Stage 5 QR delivery confirmation.
              </div>
            ) : (
              <div className="space-y-3">
                {receipts.map((r) => (
                  <div key={r.id} className="rounded-xl bg-white border border-slate-200 p-4 flex items-center justify-between">
                    <div>
                      <div className="flex items-center gap-2">
                        <ShieldCheck className="w-4 h-4 text-emerald-600" />
                        <span className="font-bold text-slate-900">{r.receiptNumber}</span>
                        <span className="text-xs text-slate-500">({r.batchCode})</span>
                      </div>
                      <p className="text-xs text-slate-600 mt-1">
                        {r.batchTitle} &bull; {r.deliveredMassKg} kg delivered &bull; {r.co2eAvoidedKg} kg CO&#8322;e abated
                      </p>
                    </div>
                    <div className="text-right">
                      <div className="text-lg font-bold text-emerald-700">${r.estimatedValueUsd}</div>
                      <div className="text-[11px] text-slate-400">Est. Tax Deduction</div>
                    </div>
                  </div>
                ))}
              </div>
            )
          ) : (
            <div className="space-y-3">
              {forecasts.map((f) => (
                <div key={f.category} className="rounded-xl bg-white border border-slate-200 p-4 space-y-1">
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-slate-900 text-sm">{f.category.replace('_', ' ')}</span>
                    <span className="text-xs font-semibold text-emerald-700">{f.totalSurplusKg} kg total ({f.batchCount} batches)</span>
                  </div>
                  <p className="text-xs text-slate-600">Avg batch: {f.avgBatchMassKg} kg &mdash; {f.prepRecommendation}</p>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
