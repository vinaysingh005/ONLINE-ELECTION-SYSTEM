import React, { useEffect, useState } from 'react';
import { Plus, Edit3, Trash2, Upload, User, X } from 'lucide-react';
import { candidateApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { LoadingSpinner, EmptyState } from '../../components/FeedbackStates';
import StatusBadge from '../../components/StatusBadge';
import ConfirmDialog from '../../components/ConfirmDialog';

const EMPTY_CANDIDATE = {
  fullName: '',
  partyName: '',
  biography: '',
  manifesto: '',
  status: 'ACTIVE',
};

export default function AdminCandidatesPage() {
  const toast = useToast();
  const [candidates, setCandidates] = useState([]);
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_CANDIDATE);
  const [photoFile, setPhotoFile] = useState(null);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadCandidates = async () => {
    setLoading(true);
    try {
      setCandidates(await candidateApi.list());
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadCandidates();
  }, []);

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_CANDIDATE);
    setPhotoFile(null);
    setModalOpen(true);
  };

  const openEdit = (c) => {
    setEditingId(c.id);
    setForm({
      fullName: c.fullName,
      partyName: c.partyName,
      biography: c.biography || '',
      manifesto: c.manifesto || '',
      status: c.status,
    });
    setPhotoFile(null);
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      let saved;
      if (editingId) {
        saved = await candidateApi.update(editingId, form);
      } else {
        saved = await candidateApi.create(form);
      }
      if (photoFile) {
        await candidateApi.uploadPhoto(saved.id, photoFile);
      }
      toast.success(editingId ? 'Candidate updated.' : 'Candidate registered.');
      setModalOpen(false);
      await loadCandidates();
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
      await candidateApi.remove(deleteTarget.id);
      toast.success('Candidate deleted.');
      setDeleteTarget(null);
      await loadCandidates();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setDeleting(false);
    }
  };

  if (loading) return <LoadingSpinner label="Loading candidates..." />;

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-extrabold text-slate-900">Candidate Management</h2>
          <p className="text-sm text-slate-600">Register candidates, upload profile photos, and manage manifestos</p>
        </div>
        <button onClick={openCreate} className="btn-primary">
          <Plus className="h-4 w-4" />
          Add Candidate
        </button>
      </div>

      {candidates.length === 0 ? (
        <EmptyState
          icon={User}
          title="No candidates registered"
          description="Add candidates to assign them to upcoming and draft elections."
          action={<button onClick={openCreate} className="btn-primary">Add Candidate</button>}
        />
      ) : (
        <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {candidates.map((c) => (
            <div key={c.id} className="card p-5 flex flex-col justify-between">
              <div>
                <div className="flex items-start gap-4">
                  {c.photoUrl ? (
                    <img
                      src={c.photoUrl}
                      alt={c.fullName}
                      className="h-14 w-14 rounded-xl object-cover border border-slate-200 shrink-0"
                    />
                  ) : (
                    <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-xl bg-navy-100 text-navy-800 font-bold text-lg">
                      {c.fullName.charAt(0)}
                    </div>
                  )}
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center justify-between gap-2">
                      <h3 className="text-base font-bold text-slate-900 truncate">{c.fullName}</h3>
                      <StatusBadge status={c.status} />
                    </div>
                    <p className="text-xs font-semibold text-navy-700 mt-0.5">{c.partyName}</p>
                  </div>
                </div>

                {c.biography && <p className="mt-4 text-xs text-slate-600 line-clamp-2">{c.biography}</p>}
                {c.manifesto && (
                  <div className="mt-3 rounded-lg bg-slate-50 p-2.5 text-xs text-slate-700 border border-slate-100">
                    <span className="font-semibold text-slate-900">Platform: </span>
                    <span className="line-clamp-2">{c.manifesto}</span>
                  </div>
                )}

                {c.elections?.length > 0 && (
                  <div className="mt-3 flex flex-wrap gap-1.5">
                    {c.elections.map((el) => (
                      <span
                        key={el.electionId}
                        className="rounded-md bg-navy-50 px-2 py-0.5 text-[11px] font-medium text-navy-800"
                      >
                        Ballot #{el.ballotNumber}: {el.electionTitle}
                      </span>
                    ))}
                  </div>
                )}
              </div>

              <div className="mt-5 pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
                <button onClick={() => openEdit(c)} className="btn-secondary py-1.5 px-3 text-xs">
                  <Edit3 className="h-3.5 w-3.5" />
                  Edit
                </button>
                <button onClick={() => setDeleteTarget(c)} className="btn-danger py-1.5 px-3 text-xs">
                  <Trash2 className="h-3.5 w-3.5" />
                  Delete
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="card w-full max-w-lg p-6 shadow-2xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3 mb-4">
              <h3 className="text-lg font-bold text-slate-900">
                {editingId ? 'Edit Candidate' : 'Add Candidate'}
              </h3>
              <button onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSave} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Full Name *</label>
                <input
                  type="text"
                  required
                  value={form.fullName}
                  onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                  className="input-field"
                />
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Party / Group *</label>
                  <input
                    type="text"
                    required
                    value={form.partyName}
                    onChange={(e) => setForm({ ...form, partyName: e.target.value })}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Status</label>
                  <select
                    value={form.status}
                    onChange={(e) => setForm({ ...form, status: e.target.value })}
                    className="input-field"
                  >
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="INACTIVE">INACTIVE</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Biography</label>
                <textarea
                  rows={2}
                  value={form.biography}
                  onChange={(e) => setForm({ ...form, biography: e.target.value })}
                  className="input-field"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Campaign Manifesto</label>
                <textarea
                  rows={3}
                  value={form.manifesto}
                  onChange={(e) => setForm({ ...form, manifesto: e.target.value })}
                  className="input-field"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">
                  Profile Photo (PNG, JPG, WebP &le; 5MB)
                </label>
                <label className="flex items-center gap-2 cursor-pointer rounded-lg border border-dashed border-slate-300 bg-slate-50 px-4 py-3 text-xs text-slate-600 hover:bg-slate-100">
                  <Upload className="h-4 w-4 text-navy-700" />
                  <span>{photoFile ? photoFile.name : 'Choose an image file...'}</span>
                  <input
                    type="file"
                    accept="image/png,image/jpeg,image/webp"
                    onChange={(e) => setPhotoFile(e.target.files?.[0] || null)}
                    className="hidden"
                  />
                </label>
              </div>

              <div className="flex justify-end gap-3 pt-3 border-t border-slate-100">
                <button type="button" onClick={() => setModalOpen(false)} className="btn-secondary">Cancel</button>
                <button type="submit" disabled={saving} className="btn-primary">
                  {saving ? 'Saving...' : 'Save Candidate'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Candidate?"
        message={`Delete "${deleteTarget?.fullName}"? Candidates already assigned to elections must be removed from ballots first.`}
        confirmLabel="Delete"
        variant="danger"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
