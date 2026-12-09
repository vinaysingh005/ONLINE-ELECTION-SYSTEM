import React, { useEffect, useState } from 'react';
import { FileSpreadsheet, Download, Printer, Users, Vote, Award, BarChart2 } from 'lucide-react';
import { adminApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner } from '../../components/FeedbackStates';

export default function AdminReportsPage() {
  const toast = useToast();
  const [dashboard, setDashboard] = useState(null);
  const [elections, setElections] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([adminApi.dashboard(), adminApi.elections()])
      .then(([dash, elList]) => {
        setDashboard(dash);
        setElections(elList);
      })
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  const download = async (url, filename) => {
    try {
      await adminApi.downloadCsv(url, filename);
      toast.success(`Downloaded ${filename}`);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  if (loading) return <LoadingSpinner label="Preparing reports center..." />;

  const reportCards = [
    {
      title: 'Voter Registry Report',
      desc: 'Export all registered voters, Voter IDs, eligibility verification status, and account state.',
      icon: Users,
      action: () => download('/admin/reports/voters/csv', 'voters-report.csv'),
    },
    {
      title: 'Candidate Directory Report',
      desc: 'Export full candidate roster, party/group affiliations, and status.',
      icon: Award,
      action: () => download('/admin/reports/candidates/csv', 'candidates-report.csv'),
    },
    {
      title: 'Elections & Participation Report',
      desc: 'Export election schedules, candidate counts, total ballots cast, and publication status.',
      icon: Vote,
      action: () => download('/admin/reports/elections/csv', 'elections-report.csv'),
    },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4 no-print">
        <div>
          <h2 className="text-2xl font-extrabold text-slate-900">Reports &amp; Exports Center</h2>
          <p className="text-sm text-slate-600">Download CSV datasets or print formatted PDF governance summaries</p>
        </div>
        <button onClick={() => window.print()} className="btn-primary">
          <Printer className="h-4 w-4" />
          Print / Save PDF Report
        </button>
      </div>

      <div className="grid gap-5 md:grid-cols-3 no-print">
        {reportCards.map((card) => {
          const Icon = card.icon;
          return (
            <div key={card.title} className="card p-6 flex flex-col justify-between">
              <div>
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-navy-50 text-navy-800">
                  <Icon className="h-5 w-5" />
                </div>
                <h3 className="mt-4 text-base font-bold text-slate-900">{card.title}</h3>
                <p className="mt-1.5 text-xs text-slate-600 leading-relaxed">{card.desc}</p>
              </div>
              <button onClick={card.action} className="btn-secondary mt-5 w-full text-xs">
                <Download className="h-4 w-4" />
                Download CSV
              </button>
            </div>
          );
        })}
      </div>

      {/* Printable Participation & Result Reports Table */}
      <div className="card p-6">
        <div className="flex items-center gap-2 mb-4">
          <BarChart2 className="h-5 w-5 text-navy-700" />
          <h3 className="text-base font-bold text-slate-900">Participation &amp; Result Summary</h3>
        </div>
        <p className="text-xs text-slate-500 mb-4">
          Verified Voters: <strong>{dashboard?.verifiedVoters}</strong> &bull; Total Registered:{' '}
          <strong>{dashboard?.totalRegisteredVoters}</strong> &bull; Total Ballots Cast:{' '}
          <strong>{dashboard?.totalVotesCast}</strong>
        </p>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Election</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Candidates</th>
                <th className="px-4 py-3 text-right">Votes Cast</th>
                <th className="px-4 py-3 text-right no-print">Result CSV</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {elections.map((el) => (
                <tr key={el.id}>
                  <td className="px-4 py-3 font-semibold text-slate-900">{el.title}</td>
                  <td className="px-4 py-3 text-xs font-semibold text-slate-600">{el.status}</td>
                  <td className="px-4 py-3 text-right">{el.candidateCount}</td>
                  <td className="px-4 py-3 text-right font-bold">{el.totalVotesCast}</td>
                  <td className="px-4 py-3 text-right no-print">
                    {el.status !== 'DRAFT' ? (
                      <button
                        onClick={() =>
                          download(`/results/${el.id}/export/csv`, `election-${el.id}-results.csv`)
                        }
                        className="inline-flex items-center gap-1 text-xs font-semibold text-navy-700 hover:underline"
                      >
                        <FileSpreadsheet className="h-3.5 w-3.5" />
                        Export Results
                      </button>
                    ) : (
                      <span className="text-xs text-slate-400">Draft</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
