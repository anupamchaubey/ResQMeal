import React, { useEffect, useState } from 'react';
import { CheckCircle2, MapPin, QrCode, Thermometer, Truck, AlertTriangle } from 'lucide-react';
import apiClient from '../api/client';
import { DeliveryRoute, RouteStop } from '../types';

export const CourierDashboard: React.FC = () => {
  const [routes, setRoutes] = useState<DeliveryRoute[]>([]);
  const [loading, setLoading] = useState(true);
  const [toast, setToast] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);
  const [scanStop, setScanStop] = useState<RouteStop | null>(null);
  const [qrInput, setQrInput] = useState('');
  const [deliveredMass, setDeliveredMass] = useState('');
  const [coolerTemp, setCoolerTemp] = useState(3.6);

  const fetchRoutes = async () => {
    setLoading(true);
    try {
      const { data } = await apiClient.get<DeliveryRoute[]>('/courier/routes/my');
      setRoutes(data);
    } catch {
      setToast({ type: 'err', msg: 'Failed to load assigned VRPTW routes.' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchRoutes();
  }, []);

  const handleOpenScan = (stop: RouteStop) => {
    setScanStop(stop);
    setQrInput(stop.qrToken); // Pre-fill for quick demo or let courier type/scan
    setDeliveredMass(String(stop.massKg));
  };

  const handleVerifyQr = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!scanStop) return;
    setToast(null);
    try {
      await apiClient.post(`/courier/stops/${scanStop.id}/verify-qr`, {
        qrToken: qrInput,
        deliveredMassKg: scanStop.stopType === 'DROPOFF' ? Number(deliveredMass) : null,
      });
      setToast({
        type: 'ok',
        msg:
          scanStop.stopType === 'PICKUP'
            ? `Pickup QR verified for ${scanStop.batchCode}. Batch is now IN_TRANSIT.`
            : `Delivery QR verified for ${scanStop.batchCode}. Tax receipt issued!`,
      });
      setScanStop(null);
      await fetchRoutes();
    } catch (err: any) {
      setToast({ type: 'err', msg: err.response?.data?.message || 'QR verification failed.' });
    }
  };

  const handleSendCoolerTelemetry = async (routeId: number) => {
    try {
      const { data } = await apiClient.post('/telemetry/cooler', {
        routeId,
        temperatureC: Number(coolerTemp),
        humidityPct: 52,
      });
      setToast({
        type: data.thermalBreach ? 'err' : 'ok',
        msg: data.thermalBreach
          ? `THERMAL BREACH ALERT: Cooler at ${coolerTemp}°C (> 8°C)! Logged to audit trail.`
          : `4G/5G Cooler telemetry logged (${coolerTemp}°C — Cold-chain intact).`,
      });
      await fetchRoutes();
    } catch {
      setToast({ type: 'err', msg: 'Failed to send cooler telemetry.' });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Courier VRPTW Dispatch &amp; Custody</h1>
        <p className="text-sm text-slate-500">
          Stage 4 ALNS Time-Windowed Routes, QR Chain-of-Custody Handoffs &amp; 4G/5G Cooler Telemetry
        </p>
      </div>

      {toast && (
        <div
          className={`p-3.5 rounded-xl border text-sm font-medium flex items-center gap-2 ${
            toast.type === 'ok'
              ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
              : 'bg-rose-50 border-rose-200 text-rose-800'
          }`}
        >
          {toast.type === 'err' && <AlertTriangle className="w-4 h-4 shrink-0" />}
          {toast.msg}
        </div>
      )}

      {loading ? (
        <div className="h-48 rounded-2xl bg-white border border-slate-200 animate-pulse" />
      ) : routes.length === 0 ? (
        <div className="rounded-2xl bg-white border border-slate-200 p-8 text-center text-sm text-slate-500">
          No VRPTW routes assigned yet. Routes are automatically generated when an NGO claims a surplus batch.
        </div>
      ) : (
        <div className="space-y-6">
          {routes.map((route) => (
            <div key={route.id} className="rounded-2xl bg-white border border-slate-200 p-5 shadow-sm space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-3">
                <div className="flex items-center gap-3">
                  <div className="p-2 rounded-xl bg-emerald-50 text-emerald-700">
                    <Truck className="w-5 h-5" />
                  </div>
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-slate-900">{route.routeCode}</span>
                      <span className="px-2 py-0.5 rounded text-xs font-semibold bg-sky-100 text-sky-800">
                        {route.status}
                      </span>
                      <span className="text-xs text-slate-500 font-mono">{route.solverAlgorithm}</span>
                    </div>
                    <p className="text-xs text-slate-500">
                      Vehicle: {route.vehicleCode} &bull; {route.totalDistanceKm} km &bull; Est. {route.estimatedDurationMin} min
                    </p>
                  </div>
                </div>

                {/* 4G/5G Cooler Telemetry Control */}
                <div className="flex items-center gap-2 bg-slate-50 border border-slate-200 rounded-xl px-3 py-1.5">
                  <Thermometer className="w-4 h-4 text-sky-600" />
                  <input
                    type="number"
                    step="0.5"
                    value={coolerTemp}
                    onChange={(e) => setCoolerTemp(Number(e.target.value))}
                    className="w-16 rounded border border-slate-300 px-2 py-1 text-xs bg-white"
                  />
                  <span className="text-xs text-slate-500">°C</span>
                  <button
                    onClick={() => handleSendCoolerTelemetry(route.id)}
                    className="px-2.5 py-1 rounded-lg bg-sky-600 text-white text-xs font-semibold hover:bg-sky-700"
                  >
                    Ping 4G/5G Cooler
                  </button>
                </div>
              </div>

              {/* Ordered Stops */}
              {route.stops.length === 0 ? (
                <p className="text-xs text-slate-500">Route completed (historical seed record).</p>
              ) : (
                <div className="space-y-2.5">
                  {route.stops.map((stop) => (
                    <div
                      key={stop.id}
                      className={`rounded-xl border p-3.5 flex flex-wrap items-center justify-between gap-3 ${
                        stop.custodyStatus === 'COMPLETED'
                          ? 'bg-emerald-50/50 border-emerald-200'
                          : 'bg-white border-slate-200'
                      }`}
                    >
                      <div className="flex items-start gap-3">
                        <div className="w-7 h-7 rounded-full bg-slate-900 text-white text-xs font-bold flex items-center justify-center shrink-0">
                          {stop.stopOrder}
                        </div>
                        <div>
                          <div className="flex items-center gap-2">
                            <span
                              className={`px-2 py-0.5 rounded text-[11px] font-bold ${
                                stop.stopType === 'PICKUP'
                                  ? 'bg-amber-100 text-amber-800'
                                  : 'bg-emerald-100 text-emerald-800'
                              }`}
                            >
                              {stop.stopType}
                            </span>
                            <span className="font-semibold text-sm text-slate-900">{stop.locationName}</span>
                          </div>
                          <p className="text-xs text-slate-500 mt-0.5 flex items-center gap-1">
                            <MapPin className="w-3.5 h-3.5" />
                            {stop.batchTitle} ({stop.massKg} kg) &bull; QR: <span className="font-mono">{stop.qrToken}</span>
                          </p>
                        </div>
                      </div>

                      {stop.custodyStatus === 'COMPLETED' ? (
                        <span className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-700">
                          <CheckCircle2 className="w-4 h-4" />
                          QR Verified
                        </span>
                      ) : (
                        <button
                          onClick={() => handleOpenScan(stop)}
                          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-600 text-white text-xs font-semibold hover:bg-emerald-700"
                        >
                          <QrCode className="w-3.5 h-3.5" />
                          Scan QR Custody
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      {/* QR Scan Modal */}
      {scanStop && (
        <div className="fixed inset-0 bg-slate-900/40 flex items-center justify-center p-4 z-50">
          <form onSubmit={handleVerifyQr} className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <QrCode className="w-5 h-5 text-emerald-600" />
              Verify {scanStop.stopType} Custody
            </h3>
            <p className="text-xs text-slate-500">
              Location: <strong>{scanStop.locationName}</strong> &bull; Batch: {scanStop.batchCode}
            </p>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Batch QR Token</label>
              <input
                type="text"
                required
                value={qrInput}
                onChange={(e) => setQrInput(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono"
              />
            </div>
            {scanStop.stopType === 'DROPOFF' && (
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Delivered Mass (kg)</label>
                <input
                  type="number"
                  step="0.1"
                  required
                  value={deliveredMass}
                  onChange={(e) => setDeliveredMass(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            )}
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setScanStop(null)}
                className="px-4 py-2 rounded-lg text-sm font-medium text-slate-600 hover:bg-slate-100"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-2 rounded-lg bg-emerald-600 text-white text-sm font-semibold hover:bg-emerald-700"
              >
                Confirm Custody Handoff
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
