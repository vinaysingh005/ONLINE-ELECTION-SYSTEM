import React, { useEffect, useState } from 'react';
import { History, ShieldCheck } from 'lucide-react';
import { voteApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner, EmptyState } from '../../components/FeedbackStates';
import StatusBadge from '../../components/StatusBadge';

export default function VoterHistoryPage() {
  const toast = useToast();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    voteApi
      .status()
      .then(setItems)
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Loading participation records..." />;

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h2 className="text-2xl font-extrabold text-slate-900">Participation History</h2>
        <p className="text-sm text-slate-600">
          Verifiable participation receipts. For ballot secrecy, your candidate choices are never stored or displayed here.
        </p>
      </div>

      {items.length === 0 ? (
        <EmptyState
          icon={History}
          title="No participation records yet"
          description="Once you cast a ballot in an active election, your receipt code will appear here."
        />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Election</th>
                <th className="px-4 py-3">Election Status</th>
                <th className="px-4 py-3">Voted At</th>
                <th className="px-4 py-3">Receipt Code</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {items.map((item) => (
                <tr key={item.electionId}>
                  <td className="px-4 py-3.5 font-semibold text-slate-900">{item.electionTitle}</td>
                  <td className="px-4 py-3.5"><StatusBadge status={item.electionStatus} /></td>
                  <td className="px-4 py-3.5 text-xs text-slate-600">
                    {item.votedAt ? new Date(item.votedAt).toLocaleString() : '—'}
                  </td>
                  <td className="px-4 py-3.5">
                    {item.receiptCode ? (
                      <span className="inline-flex items-center gap-1.5 font-mono text-xs font-bold text-emerald-700">
                        <ShieldCheck className="h-4 w-4" />
                        {item.receiptCode}
                      </span>
                    ) : (
                      '—'
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
