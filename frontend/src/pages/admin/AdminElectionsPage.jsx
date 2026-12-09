import React, { useEffect, useState } from 'react';
import {
  Plus,
  Edit3,
  Trash2,
  Send,
  Users,
  CheckCircle,
  X,
  Calendar,
  Award,
} from 'lucide-react';
import { adminApi, candidateApi, electionApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner, EmptyState } from '../../components/FeedbackStates';
import StatusBadge from '../../components/StatusBadge';
import ConfirmDialog from '../../components/ConfirmDialog';

const EMPTY_FORM = {
  title: '',
  description: '',
  electionType: 'GENERAL',
  startDate: '',
  endDate: '',
  status: 'DRAFT',
};

const toDatetimeLocal = (iso) => {
  if (!iso) return '';
  return iso.slice(0, 16);
};

export default function AdminElectionsPage() {
  const toast = useToast();
  const [elections, setElections] = useState([]);
  const [candidates, setCandidates] = useState([]);
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const [manageTarget, setManageTarget] = useState(null);
  const [assignForm, setAssignForm] = useState({ candidateId: '', ballotNumber: 1, positionTitle: 'Representative' });

  const loadData = async () => {
    setLoading(true);
    try {
      const [elList, candList] = await Promise.all([adminApi.elections(), candidateApi.list()]);
      setElections(elList);
      setCandidates(candList);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setModalOpen(true);
  };

  const openEdit = (el) => {
    setEditingId(el.id);
    setForm({
      title: el.title,
      description: el.description,
      electionType: el.electionType,
      startDate: toDatetimeLocal(el.startDate),
      endDate: toDatetimeLocal(el.endDate),
      status: el.status,
    });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        ...form,
        startDate: form.startDate.length === 16 ? `${form.startDate}:00` : form.startDate,
        endDate: form.endDate.length === 16 ? `${form.endDate}:00` : form.endDate,
      };
      if (editingId) {
        await electionApi.update(editingId, payload);
        toast.success('Election updated successfully.');
      } else {
        await electionApi.create(payload);
        toast.success('Election created successfully.');
      }
      setModalOpen(false);
      await loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await electionApi.remove(deleteTarget.id);
      toast.success('Draft election deleted.');
      setDeleteTarget(null);
      await loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setDeleting(false);
    }
  };

  const handlePublish = async (id) => {
    try {
      await electionApi.publish(id);
      toast.success('Election published!');
      await loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleToggleResults = async (el) => {
    try {
      await electionApi.publishResults(el.id, !el.publishResults);
      toast.success(el.publishResults ? 'Results unpublished.' : 'Official results published to voters!');
      await loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const openManageCandidates = async (id) => {
    try {
      const details = await electionApi.get(id);
      setManageTarget(details);
      const nextNum = (details.candidates?.length || 0) + 1;
      setAssignForm({ candidateId: '', ballotNumber: nextNum, positionTitle: 'Representative' });
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleAssignCandidate = async (e) => {
    e.preventDefault();
    if (!manageTarget) return;
    try {
      const updated = await electionApi.assignCandidate(manageTarget.id, {
        candidateId: Number(assignForm.candidateId),
        ballotNumber: Number(assignForm.ballotNumber),
        positionTitle: assignForm.positionTitle,
      });
      setManageTarget(updated);
      setAssignForm((prev) => ({ ...prev, candidateId: '', ballotNumber: (updated.candidates?.length || 0) + 1 }));
      toast.success('Candidate assigned to ballot.');
      await loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleRemoveCandidate = async (candidateId) => {
    if (!manageTarget) return;
    try {
      const updated = await electionApi.removeCandidate(manageTarget.id, candidateId);
      setManageTarget(updated);
      toast.success('Candidate removed from election.');
      await loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  if (loading) return <LoadingSpinner label="Loading elections..." />;

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-extrabold text-slate-900">Election Management</h2>
          <p className="text-sm text-slate-600">Create, schedule, assign candidates, publish, and manage election lifecycles</p>
        </div>
        <button onClick={openCreate} className="btn-primary">
          <Plus className="h-4 w-4" />
          New Election
        </button>
      </div>

      {elections.length === 0 ? (
        <EmptyState
          icon={Calendar}
          title="No elections yet"
          description="Create your first draft election, assign candidates, and publish it when ready."
          action={<button onClick={openCreate} className="btn-primary">Create Election</button>}
        />
      ) : (
        <div className="grid gap-4">
          {elections.map((el) => (
            <div key={el.id} className="card p-5 sm:p-6 flex flex-col lg:flex-row lg:items-center justify-between gap-5">
              <div className="space-y-2 flex-1">
                <div className="flex flex-wrap items-center gap-2.5">
                  <StatusBadge status={el.status} />
                  <span className="text-xs font-bold uppercase tracking-wider text-navy-700">{el.electionType}</span>
                  {el.publishResults && (
                    <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                      <CheckCircle className="h-3 w-3" /> Results Published
                    </span>
                  )}
                </div>
                <h3 className="text-lg font-bold text-slate-900">{el.title}</h3>
                <p className="text-sm text-slate-600">{el.description}</p>
                <div className="flex flex-wrap gap-4 pt-1 text-xs text-slate-500">
                  <span>Start: <strong>{new Date(el.startDate).toLocaleString()}</strong></span>
                  <span>End: <strong>{new Date(el.endDate).toLocaleString()}</strong></span>
                  <span>Candidates: <strong>{el.candidateCount}</strong></span>
                  <span>Votes Cast: <strong>{el.totalVotesCast}</strong></span>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <button
                  onClick={() => openManageCandidates(el.id)}
                  className="btn-secondary py-2 px-3 text-xs"
                >
                  <Users className="h-3.5 w-3.5" />
                  Ballot Candidates
                </button>

                {el.status !== 'COMPLETED' && (
                  <button onClick={() => openEdit(el)} className="btn-secondary py-2 px-3 text-xs">
                    <Edit3 className="h-3.5 w-3.5" />
                    Edit
                  </button>
                )}

                {el.status === 'DRAFT' && (
                  <>
                    <button onClick={() => handlePublish(el.id)} className="btn-primary py-2 px-3 text-xs">
                      <Send className="h-3.5 w-3.5" />
                      Publish
                    </button>
                    <button onClick={() => setDeleteTarget(el)} className="btn-danger py-2 px-3 text-xs">
                      <Trash2 className="h-3.5 w-3.5" />
                      Delete Draft
                    </button>
                  </>
                )}

                {el.status === 'COMPLETED' && (
                  <button onClick={() => handleToggleResults(el)} className="btn-primary py-2 px-3 text-xs">
                    <Award className="h-3.5 w-3.5" />
                    {el.publishResults ? 'Unpublish Results' : 'Publish Results'}
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Create / Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="card w-full max-w-xl p-6 shadow-2xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3 mb-4">
              <h3 className="text-lg font-bold text-slate-900">
                {editingId ? 'Edit Election' : 'Create New Election'}
              </h3>
              <button onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSave} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Election Title *</label>
                <input
                  type="text"
                  required
                  value={form.title}
                  onChange={(e) => setForm({ ...form, title: e.target.value })}
                  className="input-field"
                  placeholder="e.g., 2026 Student Council Election"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Description *</label>
                <textarea
                  required
                  rows={3}
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  className="input-field"
                  placeholder="Describe election scope, eligibility rules, and positions..."
                />
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Election Type</label>
                  <select
                    value={form.electionType}
                    onChange={(e) => setForm({ ...form, electionType: e.target.value })}
                    className="input-field"
                  >
                    <option value="GENERAL">GENERAL</option>
                    <option value="REFERENDUM">REFERENDUM</option>
                    <option value="COMMITTEE">COMMITTEE</option>
                    <option value="COUNCIL">COUNCIL</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Lifecycle Status</label>
                  <select
                    value={form.status}
                    onChange={(e) => setForm({ ...form, status: e.target.value })}
                    className="input-field"
                  >
                    <option value="DRAFT">DRAFT</option>
                    <option value="UPCOMING">UPCOMING</option>
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="COMPLETED">COMPLETED</option>
                    <option value="CANCELLED">CANCELLED</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Start Date &amp; Time *</label>
                  <input
                    type="datetime-local"
                    required
                    value={form.startDate}
                    onChange={(e) => setForm({ ...form, startDate: e.target.value })}
                    className="input-field"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">End Date &amp; Time *</label>
                  <input
                    type="datetime-local"
                    required
                    value={form.endDate}
                    onChange={(e) => setForm({ ...form, endDate: e.target.value })}
                    className="input-field"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-3 pt-3 border-t border-slate-100">
                <button type="button" onClick={() => setModalOpen(false)} className="btn-secondary">Cancel</button>
                <button type="submit" disabled={saving} className="btn-primary">
                  {saving ? 'Saving...' : editingId ? 'Save Changes' : 'Create Election'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Manage Ballot Candidates Modal */}
      {manageTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="card w-full max-w-2xl p-6 shadow-2xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3 mb-4">
              <div>
                <h3 className="text-lg font-bold text-slate-900">Manage Ballot Candidates</h3>
                <p className="text-xs text-slate-500">{manageTarget.title}</p>
              </div>
              <button onClick={() => setManageTarget(null)} className="text-slate-400 hover:text-slate-600">
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleAssignCandidate} className="grid gap-3 sm:grid-cols-12 bg-slate-50 p-4 rounded-xl border border-slate-200 mb-5">
              <div className="sm:col-span-5">
                <label className="block text-[11px] font-semibold uppercase text-slate-600 mb-1">Candidate</label>
                <select
                  required
                  value={assignForm.candidateId}
                  onChange={(e) => setAssignForm({ ...assignForm, candidateId: e.target.value })}
                  className="input-field py-2"
                >
                  <option value="">Select candidate...</option>
                  {candidates
                    .filter((c) => c.status === 'ACTIVE')
                    .map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.fullName} ({c.partyName})
                      </option>
                    ))}
                </select>
              </div>
              <div className="sm:col-span-2">
                <label className="block text-[11px] font-semibold uppercase text-slate-600 mb-1">Ballot #</label>
                <input
                  type="number"
                  min={1}
                  required
                  value={assignForm.ballotNumber}
                  onChange={(e) => setAssignForm({ ...assignForm, ballotNumber: e.target.value })}
                  className="input-field py-2"
                />
              </div>
              <div className="sm:col-span-3">
                <label className="block text-[11px] font-semibold uppercase text-slate-600 mb-1">Position</label>
                <input
                  type="text"
                  required
                  value={assignForm.positionTitle}
                  onChange={(e) => setAssignForm({ ...assignForm, positionTitle: e.target.value })}
                  className="input-field py-2"
                />
              </div>
              <div className="sm:col-span-2 flex items-end">
                <button type="submit" className="btn-primary w-full py-2 text-xs">Assign</button>
              </div>
            </form>

            <div className="space-y-2.5">
              {!manageTarget.candidates?.length ? (
                <p className="text-center py-6 text-sm text-slate-500">No candidates assigned to this ballot yet.</p>
              ) : (
                manageTarget.candidates.map((c) => (
                  <div key={c.id} className="flex items-center justify-between rounded-lg border border-slate-200 p-3">
                    <div>
                      <p className="text-sm font-bold text-slate-900">
                        #{c.ballotNumber} &mdash; {c.fullName}
                      </p>
                      <p className="text-xs text-slate-500">
                        {c.partyName} &bull; {c.positionTitle}
                      </p>
                    </div>
                    <button
                      onClick={() => handleRemoveCandidate(c.candidateId)}
                      className="text-xs font-semibold text-rose-600 hover:text-rose-800"
                    >
                      Remove
                    </button>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Draft Election?"
        message={`Are you sure you want to permanently delete "${deleteTarget?.title}"? Only draft elections can be deleted.`}
        confirmLabel="Delete Draft"
        variant="danger"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
