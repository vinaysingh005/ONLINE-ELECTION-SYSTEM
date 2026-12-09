import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Vote, Calendar, Users, ShieldCheck, ArrowRight, Lock } from 'lucide-react';
import { voteApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner, EmptyState } from '../../components/FeedbackStates';
import StatusBadge from '../../components/StatusBadge';

export default function VoterElectionsPage() {
  const toast = useToast();
  const [elections, setElections] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    voteApi
      .eligibility()
      .then(setElections)
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Checking your eligible elections..." />;

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h2 className="text-2xl font-extrabold text-slate-900">Eligible Elections</h2>
        <p className="text-sm text-slate-600">Select an active election below to inspect candidate profiles and cast your ballot</p>
      </div>

      {elections.length === 0 ? (
        <EmptyState icon={Vote} title="No elections available" description="Check back later for upcoming scheduled elections." />
      ) : (
        <div className="grid gap-5 md:grid-cols-2">
          {elections.map((el) => {
            const canVote = el.status === 'ACTIVE' && el.withinVotingWindow && el.eligible && !el.hasVoted;
            return (
              <div key={el.electionId} className="card p-6 flex flex-col justify-between">
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-bold uppercase tracking-wider text-navy-700">
                      {el.electionType}
                    </span>
                    <StatusBadge status={el.status} />
                  </div>
                  <h3 className="mt-3 text-lg font-bold text-slate-900">{el.title}</h3>
                  <p className="mt-2 text-sm text-slate-600">{el.description}</p>

                  <div className="mt-4 space-y-1.5 text-xs text-slate-500">
                    <p className="flex items-center gap-2">
                      <Calendar className="h-4 w-4 text-slate-400" />
                      {new Date(el.startDate).toLocaleString()} &ndash; {new Date(el.endDate).toLocaleString()}
                    </p>
                    <p className="flex items-center gap-2">
                      <Users className="h-4 w-4 text-slate-400" />
                      {el.candidateCount} Approved Candidates
                    </p>
                  </div>
                </div>

                <div className="mt-6 pt-4 border-t border-slate-100">
                  {el.hasVoted ? (
                    <div className="flex items-center justify-between rounded-lg bg-emerald-50 px-3.5 py-2.5 text-xs text-emerald-800 border border-emerald-200">
                      <span className="inline-flex items-center gap-1.5 font-bold">
                        <ShieldCheck className="h-4 w-4" />
                        Ballot Recorded
                      </span>
                      <span className="font-mono font-semibold">{el.receiptCode}</span>
                    </div>
                  ) : canVote ? (
                    <Link to={`/voter/vote/${el.electionId}`} className="btn-primary w-full">
                      Enter Voting Booth
                      <ArrowRight className="h-4 w-4" />
                    </Link>
                  ) : (
                    <button disabled className="btn-secondary w-full opacity-60 cursor-not-allowed">
                      <Lock className="h-4 w-4" />
                      {!el.voterVerified
                        ? 'Voter Verification Pending'
                        : el.status === 'UPCOMING'
                        ? 'Voting Not Yet Open'
                        : 'Voting Window Closed'}
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
