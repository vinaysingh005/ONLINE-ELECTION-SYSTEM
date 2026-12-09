import React from 'react';

const STATUS_STYLES = {
  ACTIVE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  VERIFIED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  APPROVED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  UPCOMING: 'bg-sky-50 text-sky-700 ring-sky-600/20',
  COMPLETED: 'bg-navy-50 text-navy-800 ring-navy-700/20',
  DRAFT: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  PENDING: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  SUSPENDED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  REJECTED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  CANCELLED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  INACTIVE: 'bg-slate-100 text-slate-600 ring-slate-500/20',
  WITHDRAWN: 'bg-rose-50 text-rose-700 ring-rose-600/20',
};

export default function StatusBadge({ status }) {
  const cls = STATUS_STYLES[status] || 'bg-slate-100 text-slate-700 ring-slate-500/20';
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${cls}`}>
      {status}
    </span>
  );
}
