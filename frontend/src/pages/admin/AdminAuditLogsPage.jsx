import React, { useEffect, useState } from 'react';
import { Search, Shield } from 'lucide-react';
import { adminApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner, EmptyState } from '../../components/FeedbackStates';

export default function AdminAuditLogsPage() {
  const toast = useToast();
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');

  useEffect(() => {
    const t = setTimeout(async () => {
      setLoading(true);
      try {
        const page = await adminApi.auditLogs({ search: search || undefined, size: 50 });
        setLogs(page.content || []);
      } catch (err) {
        toast.error(extractErrorMessage(err));
      } finally {
        setLoading(false);
      }
    }, 200);
    return () => clearTimeout(t);
  }, [search]);

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h2 className="text-2xl font-extrabold text-slate-900">Security Audit Trail</h2>
        <p className="text-sm text-slate-600">
          Immutable governance log of authentication, voter verifications, election lifecycle changes, and participation events
        </p>
      </div>

      <div className="card p-4 relative">
        <Search className="absolute left-7 top-7 h-4 w-4 text-slate-400" />
        <input
          type="text"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search audit logs by actor email, action, or details..."
          className="input-field pl-10"
        />
      </div>

      {loading ? (
        <LoadingSpinner label="Loading audit logs..." />
      ) : logs.length === 0 ? (
        <EmptyState icon={Shield} title="No audit events found" />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Timestamp</th>
                <th className="px-4 py-3">Action</th>
                <th className="px-4 py-3">Actor</th>
                <th className="px-4 py-3">Details</th>
                <th className="px-4 py-3">IP</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {logs.map((l) => (
                <tr key={l.id}>
                  <td className="px-4 py-3 whitespace-nowrap text-xs text-slate-500">
                    {new Date(l.createdAt).toLocaleString()}
                  </td>
                  <td className="px-4 py-3">
                    <span className="rounded-md bg-navy-50 px-2 py-0.5 text-xs font-bold text-navy-800">
                      {l.action}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-xs font-medium text-slate-800">{l.actorEmail}</td>
                  <td className="px-4 py-3 text-xs text-slate-600">{l.details}</td>
                  <td className="px-4 py-3 font-mono text-xs text-slate-400">{l.ipAddress}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
