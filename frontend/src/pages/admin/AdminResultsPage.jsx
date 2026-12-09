import React, { useEffect, useState } from 'react';
import { Award, Download, Printer, BarChart3, CheckCircle2, Globe } from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  PieChart,
  Pie,
  Cell,
  AreaChart,
  Area,
} from 'recharts';
import { adminApi, electionApi, resultApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner, EmptyState } from '../../components/FeedbackStates';
import StatusBadge from '../../components/StatusBadge';

const CHART_COLORS = ['#1e2daf', '#10b981', '#0ea5e9', '#f59e0b', '#6366f1', '#ec4899'];

export default function AdminResultsPage() {
  const toast = useToast();
  const [elections, setElections] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadingResult, setLoadingResult] = useState(false);

  const loadElections = async () => {
    setLoading(true);
    try {
      const list = await adminApi.elections();
      const nonDraft = list.filter((e) => e.status !== 'DRAFT');
      setElections(nonDraft);
      if (nonDraft.length > 0 && !selectedId) {
        const preferred = nonDraft.find((e) => e.status === 'COMPLETED') || nonDraft[0];
        setSelectedId(String(preferred.id));
      }
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadElections();
  }, []);

  useEffect(() => {
    if (!selectedId) return;
    setLoadingResult(true);
    resultApi
      .analytics(selectedId)
      .then(setAnalytics)
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoadingResult(false));
  }, [selectedId]);

  const handleTogglePublish = async () => {
    if (!analytics?.result) return;
    try {
      const next = !analytics.result.publishResults;
      await electionApi.publishResults(analytics.result.electionId, next);
      toast.success(next ? 'Official results published!' : 'Results unpublished.');
      const updated = await resultApi.analytics(selectedId);
      setAnalytics(updated);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleExportCsv = async () => {
    try {
      await adminApi.downloadCsv(`/results/${selectedId}/export/csv`, `election-${selectedId}-results.csv`);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  if (loading) return <LoadingSpinner label="Loading elections..." />;

  const res = analytics?.result;

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4 no-print">
        <div>
          <h2 className="text-2xl font-extrabold text-slate-900">Results &amp; Graphical Analytics</h2>
          <p className="text-sm text-slate-600">Inspect tallies, turnout analytics, winner declarations, and publish official results</p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <select
            value={selectedId}
            onChange={(e) => setSelectedId(e.target.value)}
            className="input-field w-72"
          >
            {elections.map((e) => (
              <option key={e.id} value={e.id}>
                {e.title} ({e.status})
              </option>
            ))}
          </select>
          {res && (
            <>
              <button onClick={handleExportCsv} className="btn-secondary">
                <Download className="h-4 w-4" />
                Export CSV
              </button>
              <button onClick={() => window.print()} className="btn-secondary">
                <Printer className="h-4 w-4" />
                Print / PDF
              </button>
            </>
          )}
        </div>
      </div>

      {elections.length === 0 ? (
        <EmptyState icon={BarChart3} title="No published elections" description="Publish an election first to view results and analytics." />
      ) : loadingResult || !res ? (
        <LoadingSpinner label="Computing tallies and analytics..." />
      ) : (
        <div className="space-y-6">
          {/* Header Banner */}
          <div className="card p-6 flex flex-wrap items-center justify-between gap-4">
            <div>
              <div className="flex items-center gap-2.5">
                <StatusBadge status={res.status} />
                <span className="text-xs font-bold uppercase text-navy-700">{res.electionType}</span>
                {res.publishResults && (
                  <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                    <Globe className="h-3 w-3" /> Published to Voters
                  </span>
                )}
              </div>
              <h3 className="mt-2 text-xl font-extrabold text-slate-900">{res.electionTitle}</h3>
              <p className="mt-1 text-xs text-slate-500">
                Total Votes: <strong>{res.totalVotes}</strong> &bull; Eligible Voters: <strong>{res.eligibleVotersCount}</strong> &bull; Turnout: <strong>{res.turnoutPercentage}%</strong>
              </p>
            </div>

            {res.status === 'COMPLETED' && (
              <button onClick={handleTogglePublish} className="btn-primary no-print">
                <CheckCircle2 className="h-4 w-4" />
                {res.publishResults ? 'Unpublish Results' : 'Publish Official Results'}
              </button>
            )}
          </div>

          {/* Winner Banner */}
          {res.totalVotes > 0 && (
            <div className="rounded-2xl bg-gradient-to-r from-navy-900 to-navy-700 p-6 text-white shadow-lg">
              <div className="flex items-center gap-3">
                <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-white/15">
                  <Award className="h-6 w-6 text-amber-300" />
                </div>
                <div>
                  <p className="text-xs font-bold uppercase tracking-wider text-navy-200">
                    {res.tie ? 'Current Tie Detected' : res.status === 'COMPLETED' ? 'Official Winner' : 'Current Leader (In Progress)'}
                  </p>
                  <p className="text-xl font-extrabold">{res.winnerNames.join(' & ')}</p>
                </div>
              </div>
            </div>
          )}

          {/* Charts Grid */}
          <div className="grid gap-6 lg:grid-cols-12">
            <div className="card p-6 lg:col-span-7">
              <h4 className="text-sm font-bold text-slate-900 mb-4">Candidate Vote Distribution</h4>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={res.candidates}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="fullName" tick={{ fontSize: 11 }} />
                    <YAxis allowDecimals={false} />
                    <Tooltip />
                    <Bar dataKey="voteCount" name="Votes" fill="#1e2daf" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="card p-6 lg:col-span-5">
              <h4 className="text-sm font-bold text-slate-900 mb-4">Vote Share (%)</h4>
              {res.totalVotes === 0 ? (
                <p className="py-16 text-center text-sm text-slate-500">No votes cast yet.</p>
              ) : (
                <div className="h-72">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie
                        data={res.candidates}
                        dataKey="voteCount"
                        nameKey="fullName"
                        innerRadius={45}
                        outerRadius={85}
                        paddingAngle={3}
                      >
                        {res.candidates.map((_, idx) => (
                          <Cell key={idx} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                        ))}
                      </Pie>
                      <Tooltip />
                    </PieChart>
                  </ResponsiveContainer>
                </div>
              )}
            </div>
          </div>

          {/* Timeline Chart */}
          {analytics.hourlyTimeline?.length > 0 && (
            <div className="card p-6">
              <h4 className="text-sm font-bold text-slate-900 mb-4">Ballot Submission Timeline</h4>
              <div className="h-56">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={analytics.hourlyTimeline}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="label" tick={{ fontSize: 11 }} />
                    <YAxis allowDecimals={false} />
                    <Tooltip />
                    <Area type="monotone" dataKey="votes" stroke="#1e2daf" fill="#dbe6fe" strokeWidth={2} />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </div>
          )}

          {/* Candidate Results Table */}
          <div className="card overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Ballot #</th>
                  <th className="px-4 py-3">Candidate</th>
                  <th className="px-4 py-3">Party / Group</th>
                  <th className="px-4 py-3 text-right">Votes</th>
                  <th className="px-4 py-3 text-right">Share</th>
                  <th className="px-4 py-3 text-right">Standing</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {res.candidates.map((c) => (
                  <tr key={c.candidateId}>
                    <td className="px-4 py-3 font-mono text-xs font-bold">#{c.ballotNumber}</td>
                    <td className="px-4 py-3 font-semibold text-slate-900">{c.fullName}</td>
                    <td className="px-4 py-3 text-slate-600">{c.partyName}</td>
                    <td className="px-4 py-3 text-right font-bold">{c.voteCount}</td>
                    <td className="px-4 py-3 text-right">{c.percentage}%</td>
                    <td className="px-4 py-3 text-right">
                      {c.winner ? (
                        <span className="rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-bold text-emerald-700">
                          {res.tie ? 'Tied Lead' : 'Winner'}
                        </span>
                      ) : (
                        <span className="text-xs text-slate-400">&mdash;</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
