import React, { useEffect, useState } from 'react';
import { Award, BarChart3, Download, Printer } from 'lucide-react';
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
import { adminApi, electionApi, resultApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner, EmptyState } from '../../components/FeedbackStates';

const COLORS = ['#1e2daf', '#10b981', '#0ea5e9', '#f59e0b', '#6366f1'];

export default function VoterResultsPage() {
  const toast = useToast();
  const [elections, setElections] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadingResult, setLoadingResult] = useState(false);

  useEffect(() => {
    electionApi
      .list()
      .then((list) => {
        const published = list.filter((e) => e.publishResults);
        setElections(published);
        if (published.length > 0) {
          setSelectedId(String(published[0].id));
        }
      })
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (!selectedId) return;
    setLoadingResult(true);
    resultApi
      .get(selectedId)
      .then(setResult)
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoadingResult(false));
  }, [selectedId]);

  if (loading) return <LoadingSpinner label="Checking published election results..." />;

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4 no-print">
        <div>
          <h2 className="text-2xl font-extrabold text-slate-900">Published Election Results</h2>
          <p className="text-sm text-slate-600">Official results become visible only after election completion and admin publication</p>
        </div>
        {elections.length > 0 && (
          <div className="flex items-center gap-2">
            <select
              value={selectedId}
              onChange={(e) => setSelectedId(e.target.value)}
              className="input-field w-72"
            >
              {elections.map((e) => (
                <option key={e.id} value={e.id}>{e.title}</option>
              ))}
            </select>
            <button
              onClick={() => adminApi.downloadCsv(`/results/${selectedId}/export/csv`, `election-${selectedId}-results.csv`)}
              className="btn-secondary"
            >
              <Download className="h-4 w-4" />
              CSV
            </button>
            <button onClick={() => window.print()} className="btn-secondary">
              <Printer className="h-4 w-4" />
              Print
            </button>
          </div>
        )}
      </div>

      {elections.length === 0 ? (
        <EmptyState
          icon={BarChart3}
          title="No published results yet"
          description="Results will appear here once an election completes and administrators publish the official tally."
        />
      ) : loadingResult || !result ? (
        <LoadingSpinner label="Loading official results..." />
      ) : (
        <div className="space-y-6">
          <div className="rounded-2xl bg-gradient-to-r from-navy-900 to-navy-700 p-6 text-white shadow-lg flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-white/15">
                <Award className="h-6 w-6 text-amber-300" />
              </div>
              <div>
                <p className="text-xs font-bold uppercase tracking-wider text-navy-200">
                  {result.tie ? 'Official Tie' : 'Elected Winner'}
                </p>
                <p className="text-xl font-extrabold">{result.winnerNames.join(' & ') || 'No Votes Cast'}</p>
              </div>
            </div>
            <div className="text-right text-xs text-navy-100">
              <p>Total Votes: <strong className="text-white">{result.totalVotes}</strong></p>
              <p>Voter Turnout: <strong className="text-white">{result.turnoutPercentage}%</strong></p>
            </div>
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <div className="card p-6">
              <h3 className="text-sm font-bold text-slate-900 mb-4">Votes by Candidate</h3>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={result.candidates}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="fullName" tick={{ fontSize: 11 }} />
                    <YAxis allowDecimals={false} />
                    <Tooltip />
                    <Bar dataKey="voteCount" name="Votes" fill="#1e2daf" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="card p-6">
              <h3 className="text-sm font-bold text-slate-900 mb-4">Vote Share (%)</h3>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie data={result.candidates} dataKey="voteCount" nameKey="fullName" innerRadius={45} outerRadius={80}>
                      {result.candidates.map((_, i) => (
                        <Cell key={i} fill={COLORS[i % COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          <div className="card overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Ballot #</th>
                  <th className="px-4 py-3">Candidate</th>
                  <th className="px-4 py-3">Party / Group</th>
                  <th className="px-4 py-3 text-right">Votes</th>
                  <th className="px-4 py-3 text-right">Percentage</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {result.candidates.map((c) => (
                  <tr key={c.candidateId}>
                    <td className="px-4 py-3 font-mono text-xs">#{c.ballotNumber}</td>
                    <td className="px-4 py-3 font-semibold text-slate-900">
                      {c.fullName}{' '}
                      {c.winner && (
                        <span className="ml-2 rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-bold text-emerald-700">
                          Winner
                        </span>
                      )}
                    </td>
                    <td className="px-4 py-3 text-slate-600">{c.partyName}</td>
                    <td className="px-4 py-3 text-right font-bold">{c.voteCount}</td>
                    <td className="px-4 py-3 text-right">{c.percentage}%</td>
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
