import React from 'react';
import { BatchStatus, CalibrationStatus, FreshnessTier } from '../types';

export const FreshnessBadge: React.FC<{ tier: FreshnessTier }> = ({ tier }) => {
  const styles: Record<FreshnessTier, string> = {
    FRESH: 'bg-emerald-100 text-emerald-800 border-emerald-200',
    EARLY_SPOILAGE: 'bg-amber-100 text-amber-800 border-amber-200',
    UNSAFE: 'bg-orange-100 text-orange-800 border-orange-200',
    SPOILED: 'bg-rose-100 text-rose-800 border-rose-200',
  };
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${styles[tier]}`}>
      {tier.replace('_', ' ')}
    </span>
  );
};

export const BatchStatusBadge: React.FC<{ status: BatchStatus }> = ({ status }) => {
  const styles: Record<BatchStatus, string> = {
    LOGGED: 'bg-slate-100 text-slate-700',
    AVAILABLE_FOR_CLAIM: 'bg-sky-100 text-sky-800',
    CLAIMED: 'bg-indigo-100 text-indigo-800',
    IN_TRANSIT: 'bg-violet-100 text-violet-800',
    DELIVERED: 'bg-emerald-100 text-emerald-800',
    REJECTED_AT_DELIVERY: 'bg-rose-100 text-rose-800',
    DIVERTED_BIOWASTE: 'bg-amber-100 text-amber-900',
  };
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-md text-xs font-medium ${styles[status]}`}>
      {status.replace(/_/g, ' ')}
    </span>
  );
};

export const CalibrationBadge: React.FC<{ status: CalibrationStatus }> = ({ status }) => {
  const styles: Record<CalibrationStatus, string> = {
    HEALTHY: 'bg-emerald-100 text-emerald-800',
    DRIFT_WARNING: 'bg-amber-100 text-amber-800',
    NEEDS_CALIBRATION: 'bg-rose-100 text-rose-800',
  };
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${styles[status]}`}>
      {status.replace(/_/g, ' ')}
    </span>
  );
};
