import React, { useEffect, useState } from 'react';
import {
  Users,
  Vote,
  UserCheck,
  Award,
  CheckCircle2,
  Clock,
  Activity,
  BarChart3,
} from 'lucide-react';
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
} from 'recharts';
import { adminApi, extractErrorMessage } from '../../services/api';
import { LoadingSpinner } from '../../components/FeedbackStates';
import StatusBadge from '../../components/StatusBadge';

const PIE_COLORS = ['#10b981', '#0ea5e9', '#1e2daf', '#94a3b8'];

export default function AdminDashboardPage() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    adminApi
      .dashboard()
      .then(setStats)
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Loading election governance metrics..." />;
  if (error) {
    return <div className="card p-6 text-sm text-rose-700 bg-rose-50 border-rose-200">{error}</div>;
  }

  const kpis = [
    { label: 'Registered Voters', value: stats.totalRegisteredVoters, sub: `${stats.verifiedVoters} verified • ${stats.pendingVoters} pending`, icon: Users, color: 'text-navy-700 bg-navy-50' },
    { label: 'Total Elections', value: stats.totalElections, sub: `${stats.activeElections} active • ${stats.upcomingElections} upcoming`, icon: Vote, color: 'text-emerald-700 bg-emerald-50' },
    { label: 'Completed Elections', value: stats.completedElections, sub: `${stats.draftElections} in draft`, icon: CheckCircle2, color: 'text-sky-700 bg-sky-50' },
    { label: 'Total Candidates', value: stats.totalCandidates, sub: `${stats.totalVotesCast} total ballots cast`, icon: Award, color: 'text-amber-700 bg-amber-50' },
  ];

  const lifecycleData = [
    { name: 'Active', value: stats.activeElections },
    { name: 'Upcoming', value: stats.upcomingElections },
    { name: 'Completed', value: stats.completedElections },
    { name: 'Draft', value: stats.draftElections },
  ].filter((d) => d.value > 0);

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-extrabold tracking-tight text-slate-900">Admin Overview</h2>
          <p className="text-sm text-slate-600">
            Real-time operational metrics, voter verification queue, and election participation
          </p>
        </div>
        <div className="inline-flex items-center gap-2 rounded-xl border border-navy-200 bg-navy-50 px-4 py-2 text-xs font-semibold text-navy-900">
          <UserCheck className="h-4 w-4 text-navy-700" />
          Avg Turnout: {stats.overallTurnoutPercentage}%
        </div>
      </div>

      {/* KPI Grid */}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {kpis.map((item) => {
          const Icon = item.icon;
          return (
            <div key={item.label} className="card p-5">
              <div className="flex items-center justify-between">
                <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">{item.label}</p>
                <div className={`flex h-9 w-9 items-center justify-center rounded-lg ${item.color}`}>
                  <Icon className="h-4.5 w-4.5" />
                </div>
              </div>
              <p className="mt-2 text-3xl font-extrabold text-slate-900">{item.value}</p>
              <p className="mt-1 text-xs text-slate-500">{item.sub}</p>
            </div>
          );
        })}
      </div>

      {/* Charts */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="card p-6 lg:col-span-8">
          <div className="flex items-center gap-2 mb-4">
            <BarChart3 className="h-5 w-5 text-navy-700" />
            <h3 className="text-base font-bold text-slate-900">Votes Cast by Election</h3>
          </div>
          {stats.electionSummaries.length === 0 ? (
            <p className="py-12 text-center text-sm text-slate-500">No published elections to chart yet.</p>
          ) : (
            <div className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={stats.electionSummaries} margin={{ top: 10, right: 16, left: 0, bottom: 10 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="title" tick={{ fontSize: 11 }} tickFormatter={(v) => (v.length > 20 ? v.slice(0, 20) + '…' : v)} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                  <Tooltip />
                  <Bar dataKey="votesCast" name="Votes Cast" fill="#1e2daf" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div className="card p-6 lg:col-span-4">
          <div className="flex items-center gap-2 mb-4">
            <Clock className="h-5 w-5 text-navy-700" />
            <h3 className="text-base font-bold text-slate-900">Election Lifecycle</h3>
          </div>
          {lifecycleData.length === 0 ? (
            <p className="py-12 text-center text-sm text-slate-500">No elections created.</p>
          ) : (
            <div className="h-72 flex flex-col items-center justify-center">
              <ResponsiveContainer width="100%" height="80%">
                <PieChart>
                  <Pie data={lifecycleData} dataKey="value" nameKey="name" innerRadius={50} outerRadius={80} paddingAngle={4}>
                    {lifecycleData.map((_, i) => (
                      <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
              <div className="flex flex-wrap justify-center gap-3 text-xs">
                {lifecycleData.map((d, i) => (
                  <span key={d.name} className="inline-flex items-center gap-1.5 text-slate-700">
                    <span className="h-2.5 w-2.5 rounded-full" style={{ backgroundColor: PIE_COLORS[i % PIE_COLORS.length] }} />
                    {d.name}: <strong>{d.value}</strong>
                  </span>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Election Participation Table & Recent Activities */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="card p-6 lg:col-span-6 overflow-x-auto">
          <h3 className="text-base font-bold text-slate-900 mb-4">Published Elections Summary</h3>
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-xs uppercase text-slate-500">
                <th className="pb-2.5">Election</th>
                <th className="pb-2.5">Status</th>
                <th className="pb-2.5 text-right">Votes</th>
                <th className="pb-2.5 text-right">Turnout</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {stats.electionSummaries.map((e) => (
                <tr key={e.electionId}>
                  <td className="py-3 font-medium text-slate-900 pr-3">{e.title}</td>
                  <td className="py-3"><StatusBadge status={e.status} /></td>
                  <td className="py-3 text-right font-semibold">{e.votesCast}</td>
                  <td className="py-3 text-right text-slate-600">{e.turnoutPercentage}%</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div className="card p-6 lg:col-span-6">
          <div className="flex items-center gap-2 mb-4">
            <Activity className="h-5 w-5 text-navy-700" />
            <h3 className="text-base font-bold text-slate-900">Recent Governance Activities</h3>
          </div>
          <div className="space-y-3 max-h-80 overflow-y-auto pr-1">
            {stats.recentActivities.map((log) => (
              <div key={log.id} className="rounded-lg border border-slate-100 bg-slate-50/70 p-3">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-bold text-navy-800">{log.action}</span>
                  <span className="text-[11px] text-slate-400">
                    {new Date(log.createdAt).toLocaleString()}
                  </span>
                </div>
                <p className="mt-1 text-xs text-slate-700">{log.details}</p>
                <p className="mt-0.5 text-[11px] text-slate-500">Actor: {log.actorEmail}</p>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
