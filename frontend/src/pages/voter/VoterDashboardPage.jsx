import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Vote, CheckCircle2, Clock, ShieldCheck, AlertTriangle, ArrowRight, BarChart3 } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { voteApi, extractErrorMessage } from '../../services/api';
import { LoadingSpinner } from '../../components/FeedbackStates';
import StatusBadge from '../../components/StatusBadge';

export default function VoterDashboardPage() {
  const { user } = useAuth();
  const [elections, setElections] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    voteApi
      .eligibility()
      .then(setElections)
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Loading your voter dashboard..." />;

  const activeOpen = elections.filter((e) => e.status === 'ACTIVE' && e.withinVotingWindow && !e.hasVoted);
  const votedCount = elections.filter((e) => e.hasVoted).length;
  const upcomingCount = elections.filter((e) => e.status === 'UPCOMING').length;
  const isVerified = user?.eligibilityStatus === 'VERIFIED';

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-extrabold text-slate-900">Welcome, {user?.fullName}</h2>
          <p className="text-sm text-slate-600">
            Voter ID: <span className="font-mono font-semibold text-navy-800">{user?.voterIdNumber}</span>
          </p>
        </div>
        <StatusBadge status={user?.eligibilityStatus || 'PENDING'} />
      </div>

      {!isVerified && (
        <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 flex items-start gap-3 text-sm text-amber-900">
          <AlertTriangle className="h-5 w-5 text-amber-600 shrink-0 mt-0.5" />
          <div>
            <p className="font-bold">Eligibility Verification {user?.eligibilityStatus}</p>
            <p className="mt-0.5 text-xs">
              An election administrator must verify your registration before you can cast a ballot. You can still browse upcoming elections and published results.
            </p>
          </div>
        </div>
      )}

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">{error}</div>
      )}

      <div className="grid gap-4 sm:grid-cols-3">
        <div className="card p-5">
          <div className="flex items-center justify-between">
            <p className="text-xs font-semibold uppercase text-slate-500">Action Needed</p>
            <Vote className="h-5 w-5 text-navy-700" />
          </div>
          <p className="mt-2 text-3xl font-extrabold text-slate-900">{activeOpen.length}</p>
          <p className="mt-1 text-xs text-slate-500">Active elections awaiting your ballot</p>
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between">
            <p className="text-xs font-semibold uppercase text-slate-500">Ballots Cast</p>
            <CheckCircle2 className="h-5 w-5 text-emerald-600" />
          </div>
          <p className="mt-2 text-3xl font-extrabold text-slate-900">{votedCount}</p>
          <p className="mt-1 text-xs text-slate-500">Verified participation receipts issued</p>
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between">
            <p className="text-xs font-semibold uppercase text-slate-500">Upcoming Polls</p>
            <Clock className="h-5 w-5 text-sky-600" />
          </div>
          <p className="mt-2 text-3xl font-extrabold text-slate-900">{upcomingCount}</p>
          <p className="mt-1 text-xs text-slate-500">Scheduled elections opening soon</p>
        </div>
      </div>

      {/* Active Elections List */}
      <div className="card p-6">
        <div className="flex items-center justify-between mb-4">
          <h3 className="text-base font-bold text-slate-900">Your Election Ballot Status</h3>
          <Link to="/voter/elections" className="text-xs font-semibold text-navy-700 hover:underline">
            View All Elections &rarr;
          </Link>
        </div>

        <div className="space-y-3">
          {elections.map((el) => (
            <div
              key={el.electionId}
              className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 rounded-xl border border-slate-200 p-4"
            >
              <div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={el.status} />
                  <span className="text-xs font-semibold text-navy-700">{el.electionType}</span>
                </div>
                <h4 className="mt-1.5 text-base font-bold text-slate-900">{el.title}</h4>
                <p className="text-xs text-slate-500 mt-0.5">
                  Window: {new Date(el.startDate).toLocaleString()} &ndash; {new Date(el.endDate).toLocaleString()}
                </p>
              </div>

              <div className="shrink-0">
                {el.hasVoted ? (
                  <span className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-50 px-3 py-2 text-xs font-bold text-emerald-700 border border-emerald-200">
                    <ShieldCheck className="h-4 w-4" />
                    Voted &bull; {el.receiptCode}
                  </span>
                ) : el.status === 'ACTIVE' && el.withinVotingWindow && el.eligible ? (
                  <Link to={`/voter/vote/${el.electionId}`} className="btn-primary text-xs">
                    Vote Now
                    <ArrowRight className="h-4 w-4" />
                  </Link>
                ) : el.status === 'COMPLETED' ? (
                  <Link to="/voter/results" className="btn-secondary text-xs">
                    <BarChart3 className="h-4 w-4" />
                    Check Results
                  </Link>
                ) : (
                  <span className="text-xs font-medium text-slate-500">
                    {!el.voterVerified ? 'Verification Required' : 'Voting Closed / Not Open'}
                  </span>
                )}
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
