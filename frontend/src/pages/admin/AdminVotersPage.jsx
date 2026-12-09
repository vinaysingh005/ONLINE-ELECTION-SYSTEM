import React, { useEffect, useState } from 'react';
import { Search, CheckCircle, XCircle, Eye, ShieldOff, ShieldCheck, X } from 'lucide-react';
import { adminApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner, EmptyState } from '../../components/FeedbackStates';
import StatusBadge from '../../components/StatusBadge';

export default function AdminVotersPage() {
  const toast = useToast();
  const [voters, setVoters] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [eligibilityFilter, setEligibilityFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [selectedVoter, setSelectedVoter] = useState(null);

  const loadVoters = async () => {
    setLoading(true);
    try {
      const page = await adminApi.voters({
        search: search || undefined,
        eligibility: eligibilityFilter || undefined,
        accountStatus: statusFilter || undefined,
        size: 50,
      });
      setVoters(page.content || []);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const t = setTimeout(loadVoters, 200);
    return () => clearTimeout(t);
  }, [search, eligibilityFilter, statusFilter]);

  const handleVerify = async (voterId, eligibilityStatus) => {
    const reason =
      eligibilityStatus === 'REJECTED'
        ? window.prompt('Enter rejection reason (optional):') || 'Eligibility criteria not met'
        : null;
    try {
      await adminApi.verifyVoter(voterId, { eligibilityStatus, reason });
      toast.success(`Voter eligibility set to ${eligibilityStatus}.`);
      await loadVoters();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleToggleAccount = async (voter) => {
    const nextStatus = voter.accountStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    try {
      await adminApi.updateVoterStatus(voter.id, { status: nextStatus });
      toast.success(`Account ${nextStatus === 'ACTIVE' ? 'activated' : 'suspended'}.`);
      await loadVoters();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h2 className="text-2xl font-extrabold text-slate-900">Voter Registry &amp; Verification</h2>
        <p className="text-sm text-slate-600">Verify voter eligibility, manage account status, and inspect registrations</p>
      </div>

      {/* Filters */}
      <div className="card p-4 grid gap-3 sm:grid-cols-12">
        <div className="sm:col-span-6 relative">
          <Search className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by name, email, or Voter ID..."
            className="input-field pl-10"
          />
        </div>
        <div className="sm:col-span-3">
          <select
            value={eligibilityFilter}
            onChange={(e) => setEligibilityFilter(e.target.value)}
            className="input-field"
          >
            <option value="">All Eligibility</option>
            <option value="PENDING">PENDING</option>
            <option value="VERIFIED">VERIFIED</option>
            <option value="REJECTED">REJECTED</option>
          </select>
        </div>
        <div className="sm:col-span-3">
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="input-field"
          >
            <option value="">All Account Status</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="SUSPENDED">SUSPENDED</option>
          </select>
        </div>
      </div>

      {loading ? (
        <LoadingSpinner label="Searching voter registry..." />
      ) : voters.length === 0 ? (
        <EmptyState title="No voters matched your filters" description="Try clearing the search query or filters." />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Voter ID</th>
                <th className="px-4 py-3">Full Name &amp; Email</th>
                <th className="px-4 py-3">Eligibility</th>
                <th className="px-4 py-3">Account</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {voters.map((v) => (
                <tr key={v.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3.5 font-mono text-xs font-semibold text-navy-800">{v.voterIdNumber}</td>
                  <td className="px-4 py-3.5">
                    <p className="font-semibold text-slate-900">{v.fullName}</p>
                    <p className="text-xs text-slate-500">{v.email}</p>
                  </td>
                  <td className="px-4 py-3.5"><StatusBadge status={v.eligibilityStatus} /></td>
                  <td className="px-4 py-3.5"><StatusBadge status={v.accountStatus} /></td>
                  <td className="px-4 py-3.5 text-right">
                    <div className="inline-flex items-center gap-1.5">
                      {v.eligibilityStatus !== 'VERIFIED' && (
                        <button
                          onClick={() => handleVerify(v.id, 'VERIFIED')}
                          title="Approve Eligibility"
                          className="rounded-lg bg-emerald-50 p-1.5 text-emerald-700 hover:bg-emerald-100"
                        >
                          <CheckCircle className="h-4 w-4" />
                        </button>
                      )}
                      {v.eligibilityStatus !== 'REJECTED' && (
                        <button
                          onClick={() => handleVerify(v.id, 'REJECTED')}
                          title="Reject Eligibility"
                          className="rounded-lg bg-rose-50 p-1.5 text-rose-700 hover:bg-rose-100"
                        >
                          <XCircle className="h-4 w-4" />
                        </button>
                      )}
                      <button
                        onClick={() => handleToggleAccount(v)}
                        title={v.accountStatus === 'ACTIVE' ? 'Suspend Account' : 'Activate Account'}
                        className="rounded-lg bg-slate-100 p-1.5 text-slate-700 hover:bg-slate-200"
                      >
                        {v.accountStatus === 'ACTIVE' ? (
                          <ShieldOff className="h-4 w-4" />
                        ) : (
                          <ShieldCheck className="h-4 w-4 text-emerald-700" />
                        )}
                      </button>
                      <button
                        onClick={() => setSelectedVoter(v)}
                        title="View Details"
                        className="rounded-lg bg-navy-50 p-1.5 text-navy-700 hover:bg-navy-100"
                      >
                        <Eye className="h-4 w-4" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {selectedVoter && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="card w-full max-w-md p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3 mb-4">
              <h3 className="text-lg font-bold text-slate-900">Voter Profile Details</h3>
              <button onClick={() => setSelectedVoter(null)} className="text-slate-400 hover:text-slate-600">
                <X className="h-5 w-5" />
              </button>
            </div>
            <dl className="space-y-2.5 text-sm">
              <div className="flex justify-between"><dt className="text-slate-500">Voter ID</dt><dd className="font-mono font-semibold">{selectedVoter.voterIdNumber}</dd></div>
              <div className="flex justify-between"><dt className="text-slate-500">Full Name</dt><dd className="font-semibold">{selectedVoter.fullName}</dd></div>
              <div className="flex justify-between"><dt className="text-slate-500">Email</dt><dd>{selectedVoter.email}</dd></div>
              <div className="flex justify-between"><dt className="text-slate-500">Date of Birth</dt><dd>{selectedVoter.dateOfBirth}</dd></div>
              <div className="flex justify-between"><dt className="text-slate-500">National ID Last 4</dt><dd>••••{selectedVoter.nationalIdLast4}</dd></div>
              <div className="flex justify-between"><dt className="text-slate-500">Phone</dt><dd>{selectedVoter.phone || '—'}</dd></div>
              <div className="flex justify-between"><dt className="text-slate-500">Address</dt><dd>{selectedVoter.address || '—'}</dd></div>
              <div className="flex justify-between"><dt className="text-slate-500">Eligibility</dt><dd><StatusBadge status={selectedVoter.eligibilityStatus} /></dd></div>
              <div className="flex justify-between"><dt className="text-slate-500">Account Status</dt><dd><StatusBadge status={selectedVoter.accountStatus} /></dd></div>
            </dl>
          </div>
        </div>
      )}
    </div>
  );
}
