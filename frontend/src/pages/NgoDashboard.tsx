import React, { useEffect, useState } from 'react';
import { CheckCircle2, Clock, HeartHandshake, MapPin, Star, Truck } from 'lucide-react';
import apiClient from '../api/client';
import { DeliveryRoute, SurplusBatch } from '../types';
import { BatchStatusBadge, FreshnessBadge } from '../components/StatusBadge';

export const NgoDashboard: React.FC = () => {
  const [available, setAvailable] = useState<SurplusBatch[]>([]);
  const [claimed, setClaimed] = useState<SurplusBatch[]>([]);
  const [routes, setRoutes] = useState<DeliveryRoute[]>([]);
  const [loading, setLoading] = useState(true);
  const [toast, setToast] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);
  const [ratingBatchId, setRatingBatchId] = useState<number | null>(null);
  const [qualityRating, setQualityRating] = useState(5);
  const [accepted, setAccepted] = useState(true);
  const [notes, setNotes] = useState('');

  const fetchData = async () => {
    setLoading(true);
    try {
      const [availRes, claimedRes, routesRes] = await Promise.all([
        apiClient.get<SurplusBatch[]>('/batches/ngo/available'),
        apiClient.get<SurplusBatch[]>('/batches/ngo/claimed'),
        apiClient.get<DeliveryRoute[]>('/courier/routes/all'),
      ]);
      setAvailable(availRes.data);
      setClaimed(claimedRes.data);
      setRoutes(routesRes.data);
    } catch {
      setToast({ type: 'err', msg: 'Failed to load NGO feed.' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  const handleClaim = async (batchId: number) => {
    setToast(null);
    try {
      const { data } = await apiClient.post<SurplusBatch>(`/batches/${batchId}/claim`);
      setToast({
        type: 'ok',
        msg: `Claimed ${data.batchCode}! ALNS VRPTW solver has dispatched an insulated courier.`,
      });
      await fetchData();
    } catch (err: any) {
      setToast({
        type: 'err',
        msg: err.response?.data?.message || 'Unable to claim batch (it may have been claimed concurrently).',
      });
    }
  };

  const handleSubmitFeedback = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!ratingBatchId) return;
    try {
      await apiClient.post(`/batches/${ratingBatchId}/feedback`, {
        qualityRating,
        accepted,
        notes,
        rejectionReason: accepted ? undefined : 'Quality/thermal threshold not met',
      });
      setToast({ type: 'ok', msg: 'Stage 5 quality feedback recorded; reliability score A_ij updated.' });
      setRatingBatchId(null);
      setNotes('');
      await fetchData();
    } catch (err: any) {
      setToast({ type: 'err', msg: err.response?.data?.message || 'Feedback submission failed.' });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">NGO &amp; Shelter Rescue Feed</h1>
        <p className="text-sm text-slate-500">
          Stage 3 Multi-Criteria Matched Surplus (S_ij), Optimistic Claiming &amp; Stage 5 Quality Rating
        </p>
      </div>

      {toast && (
        <div
          className={`p-3.5 rounded-xl border text-sm font-medium ${
            toast.type === 'ok'
              ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
              : 'bg-rose-50 border-rose-200 text-rose-800'
          }`}
        >
          {toast.msg}
        </div>
      )}

      {/* Available Matches */}
      <section className="space-y-3">
        <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
          <HeartHandshake className="w-5 h-5 text-emerald-600" />
          Matched Surplus Ready to Claim ({available.length})
        </h2>

        {loading ? (
          <div className="h-32 rounded-2xl bg-white border border-slate-200 animate-pulse" />
        ) : available.length === 0 ? (
          <div className="rounded-xl bg-white border border-slate-200 p-6 text-sm text-slate-500">
            No unmatched surplus batches currently meet your allergen and capacity criteria.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {available.map((b) => {
              const match = b.matches[0];
              return (
                <div key={b.id} className="rounded-2xl bg-white border border-slate-200 p-5 shadow-sm space-y-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <h3 className="font-bold text-slate-900">{b.title}</h3>
                      <p className="text-xs text-slate-500">
                        {b.donorName} &bull; {b.donorAddress}
                      </p>
                    </div>
                    <FreshnessBadge tier={b.freshnessTier} />
                  </div>

                  <div className="grid grid-cols-3 gap-2 text-xs bg-slate-50 rounded-xl p-3">
                    <div>
                      <span className="text-slate-400 block">Mass</span>
                      <span className="font-bold text-slate-800">{b.massKg} kg</span>
                    </div>
                    <div>
                      <span className="text-slate-400 block">RSL (L_hat)</span>
                      <span className="font-bold text-emerald-700 flex items-center gap-1">
                        <Clock className="w-3.5 h-3.5" />
                        {b.rslHours} h
                      </span>
                    </div>
                    <div>
                      <span className="text-slate-400 block">Utility S_ij</span>
                      <span className="font-bold text-sky-700">
                        {match ? `${(match.utilityScore * 100).toFixed(1)}%` : '—'}
                      </span>
                    </div>
                  </div>

                  <div className="flex items-center justify-between text-xs text-slate-500">
                    <span className="flex items-center gap-1">
                      <MapPin className="w-3.5 h-3.5" />
                      {match ? `${match.distanceKm} km away (${match.notifiedTier})` : ''}
                    </span>
                    <span>Allergens: {b.allergens || 'None'}</span>
                  </div>

                  <button
                    onClick={() => handleClaim(b.id)}
                    className="w-full py-2.5 rounded-xl bg-emerald-600 text-white font-semibold text-sm hover:bg-emerald-700 transition"
                  >
                    Accept &amp; Lock Inventory
                  </button>
                </div>
              );
            })}
          </div>
        )}
      </section>

      {/* Claimed & Live Transit */}
      <section className="space-y-3">
        <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
          <Truck className="w-5 h-5 text-sky-600" />
          Your Claimed &amp; Delivered Batches ({claimed.length})
        </h2>

        {claimed.length === 0 ? (
          <div className="rounded-xl bg-white border border-slate-200 p-6 text-sm text-slate-500">
            You have not claimed any surplus batches yet.
          </div>
        ) : (
          <div className="space-y-3">
            {claimed.map((b) => {
              const activeRoute = routes.find((r) => r.stops.some((s) => s.batchId === b.id));
              return (
                <div key={b.id} className="rounded-xl bg-white border border-slate-200 p-4 flex flex-wrap items-center justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-slate-900">{b.title}</span>
                      <BatchStatusBadge status={b.status} />
                    </div>
                    <p className="text-xs text-slate-500">
                      {b.batchCode} &bull; {b.massKg} kg &bull; From {b.donorName}
                      {activeRoute && ` • Courier: ${activeRoute.courierName} (${activeRoute.coolerTempC}°C)`}
                    </p>
                  </div>

                  {b.status === 'DELIVERED' && (
                    <button
                      onClick={() => setRatingBatchId(b.id)}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-sky-50 text-sky-700 text-xs font-semibold hover:bg-sky-100"
                    >
                      <Star className="w-3.5 h-3.5" />
                      Rate Quality
                    </button>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </section>

      {/* Stage 5 Feedback Modal */}
      {ratingBatchId && (
        <div className="fixed inset-0 bg-slate-900/40 flex items-center justify-center p-4 z-50">
          <form
            onSubmit={handleSubmitFeedback}
            className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl"
          >
            <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <CheckCircle2 className="w-5 h-5 text-emerald-600" />
              Stage 5 Delivery Quality Feedback
            </h3>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Quality Rating (1–5)</label>
              <input
                type="number"
                min={1}
                max={5}
                value={qualityRating}
                onChange={(e) => setQualityRating(Number(e.target.value))}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <label className="flex items-center gap-2 text-sm text-slate-700">
              <input
                type="checkbox"
                checked={accepted}
                onChange={(e) => setAccepted(e.target.checked)}
                className="rounded border-slate-300 text-emerald-600"
              />
              Accept batch for human consumption
            </label>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Notes</label>
              <textarea
                rows={2}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="Temperature intact, packaging sealed..."
              />
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setRatingBatchId(null)}
                className="px-4 py-2 rounded-lg text-sm font-medium text-slate-600 hover:bg-slate-100"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-2 rounded-lg bg-emerald-600 text-white text-sm font-semibold hover:bg-emerald-700"
              >
                Submit Feedback
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
