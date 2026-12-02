import React, { useEffect, useState } from 'react';
import { Cpu, RefreshCw, ShieldCheck, Users, ClipboardList } from 'lucide-react';
import apiClient from '../api/client';
import { AdminOverview, VerificationStatus } from '../types';
import { CalibrationBadge } from '../components/StatusBadge';

export const AdminDashboard: React.FC = () => {
  const [overview, setOverview] = useState<AdminOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [toast, setToast] = useState<string | null>(null);

  const fetchOverview = async () => {
    setLoading(true);
    try {
      const { data } = await apiClient.get<AdminOverview>('/admin/overview');
      setOverview(data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchOverview();
  }, []);

  const handleUserStatus = async (userId: number, status: VerificationStatus) => {
    await apiClient.patch(`/admin/users/${userId}/status?status=${status}`);
    setToast(`Updated user #${userId} status to ${status}.`);
    await fetchOverview();
  };

  const handleRecalibrate = async (stationId: number) => {
    await apiClient.post(`/admin/stations/${stationId}/recalibrate`);
    setToast(`Clean-air baseline recalibrated for IoT station #${stationId}.`);
    await fetchOverview();
  };

  if (loading || !overview) {
    return <div className="h-64 rounded-2xl bg-white border border-slate-200 animate-pulse" />;
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">System Administrator Control</h1>
        <p className="text-sm text-slate-500">
          Stakeholder Credentialing, IoT Sensor Drift Monitoring, ESG KPIs &amp; Regulatory Audit Logs
        </p>
      </div>

      {toast && (
        <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-sm font-medium">
          {toast}
        </div>
      )}

      {/* KPI Summary Strip */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="rounded-xl bg-white border border-slate-200 p-4">
          <div className="text-xs font-semibold text-slate-500">FRR (Target &ge; 85%)</div>
          <div className="text-2xl font-bold text-emerald-700 mt-1">{overview.kpis.foodRecoveryRatePct}%</div>
        </div>
        <div className="rounded-xl bg-white border border-slate-200 p-4">
          <div className="text-xs font-semibold text-slate-500">MTTR (Target &le; 45m)</div>
          <div className="text-2xl font-bold text-slate-900 mt-1">{overview.kpis.meanTimeToRescueMin} min</div>
        </div>
        <div className="rounded-xl bg-white border border-slate-200 p-4">
          <div className="text-xs font-semibold text-slate-500">SRR (Target &lt; 2%)</div>
          <div className="text-2xl font-bold text-slate-900 mt-1">{overview.kpis.spoilageRejectionRatePct}%</div>
        </div>
        <div className="rounded-xl bg-white border border-slate-200 p-4">
          <div className="text-xs font-semibold text-slate-500">Net Avoided GHG</div>
          <div className="text-2xl font-bold text-emerald-700 mt-1">{overview.kpis.netAvoidedGhgKg} kg</div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* IoT Hardware Health */}
        <section className="rounded-2xl bg-white border border-slate-200 p-5 space-y-3">
          <h2 className="font-bold text-slate-900 flex items-center gap-2">
            <Cpu className="w-5 h-5 text-sky-600" />
            IoT Station Health &amp; Drift Calibration
          </h2>
          <div className="space-y-2.5">
            {overview.iotStations.map((st) => (
              <div key={st.id} className="rounded-xl border border-slate-200 p-3 flex items-center justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-sm text-slate-900">{st.stationCode}</span>
                    <CalibrationBadge status={st.calibrationStatus} />
                  </div>
                  <p className="text-xs text-slate-500">{st.donorName} &bull; {st.protocol}</p>
                </div>
                <button
                  onClick={() => handleRecalibrate(st.id)}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-emerald-50 hover:text-emerald-700 text-xs font-semibold text-slate-700"
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                  Recalibrate
                </button>
              </div>
            ))}
          </div>
        </section>

        {/* Stakeholder Credentialing */}
        <section className="rounded-2xl bg-white border border-slate-200 p-5 space-y-3">
          <h2 className="font-bold text-slate-900 flex items-center gap-2">
            <Users className="w-5 h-5 text-emerald-600" />
            Stakeholder Credentialing
          </h2>
          <div className="space-y-2 max-h-72 overflow-y-auto pr-1">
            {overview.pendingUsers.map((u) => (
              <div key={u.id} className="rounded-xl border border-slate-200 p-3 flex items-center justify-between gap-2">
                <div>
                  <div className="text-sm font-semibold text-slate-900">{u.organizationName}</div>
                  <div className="text-xs text-slate-500">
                    {u.role} &bull; {u.email} &bull; <strong>{u.verificationStatus}</strong>
                  </div>
                </div>
                {u.role !== 'ADMIN' && (
                  <div className="flex gap-1.5">
                    {u.verificationStatus !== 'VERIFIED' && (
                      <button
                        onClick={() => handleUserStatus(u.id, 'VERIFIED')}
                        className="px-2.5 py-1 rounded bg-emerald-600 text-white text-xs font-semibold"
                      >
                        Verify
                      </button>
                    )}
                    {u.verificationStatus !== 'SUSPENDED' && (
                      <button
                        onClick={() => handleUserStatus(u.id, 'SUSPENDED')}
                        className="px-2.5 py-1 rounded bg-rose-50 text-rose-700 text-xs font-semibold hover:bg-rose-100"
                      >
                        Suspend
                      </button>
                    )}
                  </div>
                )}
              </div>
            ))}
          </div>
        </section>
      </div>

      {/* Regulatory Audit Logs */}
      <section className="rounded-2xl bg-white border border-slate-200 p-5 space-y-3">
        <h2 className="font-bold text-slate-900 flex items-center gap-2">
          <ClipboardList className="w-5 h-5 text-slate-600" />
          Regulatory Chain-of-Custody &amp; Audit Logs
        </h2>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 uppercase">
              <tr>
                <th className="px-3 py-2">Action</th>
                <th className="px-3 py-2">Role</th>
                <th className="px-3 py-2">Entity</th>
                <th className="px-3 py-2">Details</th>
                <th className="px-3 py-2">Timestamp</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {overview.recentAuditLogs.slice(0, 15).map((log) => (
                <tr key={log.id}>
                  <td className="px-3 py-2 font-mono font-semibold text-slate-800">{log.action}</td>
                  <td className="px-3 py-2 text-slate-600">{log.actorRole || 'SYSTEM'}</td>
                  <td className="px-3 py-2 text-slate-600">{log.entityType} #{log.entityId}</td>
                  <td className="px-3 py-2 text-slate-700">{log.details}</td>
                  <td className="px-3 py-2 text-slate-400">{new Date(log.createdAt).toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
};
