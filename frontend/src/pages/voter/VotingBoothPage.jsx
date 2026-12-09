import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { CheckCircle2, ShieldCheck, ArrowLeft, Info, Vote } from 'lucide-react';
import { electionApi, voteApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner } from '../../components/FeedbackStates';
import ConfirmDialog from '../../components/ConfirmDialog';

export default function VotingBoothPage() {
  const { electionId } = useParams();
  const navigate = useNavigate();
  const toast = useToast();

  const [election, setElection] = useState(null);
  const [selectedCandidate, setSelectedCandidate] = useState(null);
  const [loading, setLoading] = useState(true);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [receipt, setReceipt] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    electionApi
      .get(electionId)
      .then(setElection)
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [electionId]);

  const handleConfirmVote = async () => {
    if (!selectedCandidate) return;
    setSubmitting(true);
    try {
      const res = await voteApi.cast({
        electionId: Number(electionId),
        candidateId: selectedCandidate.candidateId,
      });
      setReceipt(res);
      setConfirmOpen(false);
      toast.success('Your ballot has been securely recorded!');
    } catch (err) {
      setConfirmOpen(false);
      toast.error(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingSpinner label="Loading official ballot..." />;

  if (error) {
    return (
      <div className="card p-6 space-y-4">
        <p className="text-sm text-rose-700">{error}</p>
        <button onClick={() => navigate('/voter/elections')} className="btn-secondary">
          Back to Elections
        </button>
      </div>
    );
  }

  if (receipt) {
    return (
      <div className="max-w-xl mx-auto card p-8 text-center space-y-5 animate-slide-up">
        <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-full bg-emerald-100 text-emerald-700">
          <CheckCircle2 className="h-9 w-9" />
        </div>
        <div>
          <h2 className="text-2xl font-extrabold text-slate-900">Vote Confirmation</h2>
          <p className="mt-1 text-sm text-slate-600">{receipt.electionTitle}</p>
        </div>

        <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-left space-y-2 text-sm">
          <div className="flex justify-between">
            <span className="text-emerald-800">Receipt Code</span>
            <span className="font-mono font-bold text-emerald-950">{receipt.receiptCode}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-emerald-800">Recorded At</span>
            <span className="font-medium text-emerald-950">{new Date(receipt.votedAt).toLocaleString()}</span>
          </div>
        </div>

        <p className="text-xs text-slate-500 leading-relaxed">{receipt.notice}</p>

        <div className="flex justify-center gap-3 pt-2">
          <button onClick={() => navigate('/voter/history')} className="btn-primary">
            View Participation History
          </button>
          <button onClick={() => navigate('/voter')} className="btn-secondary">
            Return to Dashboard
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <button
        onClick={() => navigate('/voter/elections')}
        className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600 hover:text-navy-800"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Eligible Elections
      </button>

      <div className="card p-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <span className="text-xs font-bold uppercase tracking-wider text-navy-700">Official Ballot</span>
            <h2 className="mt-1 text-2xl font-extrabold text-slate-900">{election.title}</h2>
            <p className="mt-1 text-sm text-slate-600">{election.description}</p>
          </div>
        </div>

        <div className="mt-4 flex items-start gap-2.5 rounded-xl border border-navy-100 bg-navy-50/70 p-3.5 text-xs text-navy-900">
          <Info className="h-4 w-4 text-navy-700 shrink-0 mt-0.5" />
          <p>
            Select <strong>one candidate</strong> below. Your participation status is recorded in the voter
            ledger while your candidate choice is written to a decoupled ballot table without your voter ID.
          </p>
        </div>
      </div>

      {/* Candidate Selection Grid */}
      <div className="grid gap-4 md:grid-cols-2">
        {election.candidates?.map((c) => {
          const isSelected = selectedCandidate?.candidateId === c.candidateId;
          return (
            <button
              key={c.id}
              type="button"
              onClick={() => setSelectedCandidate(c)}
              className={`text-left rounded-2xl border-2 p-5 transition-all ${
                isSelected
                  ? 'border-navy-700 bg-navy-50/60 shadow-md ring-2 ring-navy-600/20'
                  : 'border-slate-200 bg-white hover:border-navy-300'
              }`}
            >
              <div className="flex items-start gap-4">
                {c.photoUrl ? (
                  <img
                    src={c.photoUrl}
                    alt={c.fullName}
                    className="h-14 w-14 rounded-xl object-cover border border-slate-200 shrink-0"
                  />
                ) : (
                  <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-xl bg-navy-800 text-white font-bold text-lg">
                    #{c.ballotNumber}
                  </div>
                )}

                <div className="flex-1 min-w-0">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-bold uppercase text-navy-700">
                      Ballot #{c.ballotNumber} &bull; {c.positionTitle}
                    </span>
                    {isSelected && <CheckCircle2 className="h-5 w-5 text-navy-700 shrink-0" />}
                  </div>
                  <h3 className="mt-1 text-lg font-bold text-slate-900">{c.fullName}</h3>
                  <p className="text-xs font-semibold text-slate-600">{c.partyName}</p>
                </div>
              </div>

              {c.manifesto && (
                <p className="mt-4 text-xs text-slate-600 leading-relaxed border-t border-slate-100 pt-3">
                  <strong className="text-slate-800">Platform:</strong> {c.manifesto}
                </p>
              )}
            </button>
          );
        })}
      </div>

      {/* Submit Bar */}
      <div className="card p-5 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-2.5 text-sm">
          <ShieldCheck className="h-5 w-5 text-emerald-600" />
          <span>
            Selected:{' '}
            <strong className="text-slate-900">
              {selectedCandidate ? `${selectedCandidate.fullName} (#${selectedCandidate.ballotNumber})` : 'None selected'}
            </strong>
          </span>
        </div>

        <button
          type="button"
          disabled={!selectedCandidate}
          onClick={() => setConfirmOpen(true)}
          className="btn-primary px-6"
        >
          <Vote className="h-4 w-4" />
          Review &amp; Cast Vote
        </button>
      </div>

      <ConfirmDialog
        open={confirmOpen}
        title="Confirm Your Ballot Submission"
        message={`You are about to cast your vote for "${selectedCandidate?.fullName}" (${selectedCandidate?.partyName}) in "${election.title}". Once submitted, your vote cannot be changed or cast again.`}
        confirmLabel="Submit Final Ballot"
        loading={submitting}
        onConfirm={handleConfirmVote}
        onCancel={() => setConfirmOpen(false)}
      />
    </div>
  );
}
