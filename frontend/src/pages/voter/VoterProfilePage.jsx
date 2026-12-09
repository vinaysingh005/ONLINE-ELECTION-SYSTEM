import React, { useState } from 'react';
import { KeyRound, UserCheck } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { authApi, extractErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import StatusBadge from '../../components/StatusBadge';

export default function VoterProfilePage() {
  const { user } = useAuth();
  const toast = useToast();

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [saving, setSaving] = useState(false);

  const handlePasswordChange = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await authApi.changePassword({ currentPassword, newPassword });
      toast.success('Password updated successfully.');
      setCurrentPassword('');
      setNewPassword('');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6 max-w-3xl animate-fade-in">
      <div>
        <h2 className="text-2xl font-extrabold text-slate-900">Profile &amp; Account Security</h2>
        <p className="text-sm text-slate-600">Inspect your voter credentials and manage your password</p>
      </div>

      <div className="card p-6">
        <div className="flex items-center gap-2.5 mb-4">
          <UserCheck className="h-5 w-5 text-navy-700" />
          <h3 className="text-base font-bold text-slate-900">Voter Identity Summary</h3>
        </div>
        <dl className="grid gap-4 sm:grid-cols-2 text-sm">
          <div>
            <dt className="text-xs uppercase text-slate-500 font-semibold">Full Name</dt>
            <dd className="mt-1 font-semibold text-slate-900">{user?.fullName}</dd>
          </div>
          <div>
            <dt className="text-xs uppercase text-slate-500 font-semibold">Email</dt>
            <dd className="mt-1 text-slate-800">{user?.email}</dd>
          </div>
          <div>
            <dt className="text-xs uppercase text-slate-500 font-semibold">Voter ID Number</dt>
            <dd className="mt-1 font-mono font-bold text-navy-800">{user?.voterIdNumber || '—'}</dd>
          </div>
          <div>
            <dt className="text-xs uppercase text-slate-500 font-semibold">Eligibility Status</dt>
            <dd className="mt-1"><StatusBadge status={user?.eligibilityStatus || 'PENDING'} /></dd>
          </div>
        </dl>
      </div>

      <div className="card p-6">
        <div className="flex items-center gap-2.5 mb-4">
          <KeyRound className="h-5 w-5 text-navy-700" />
          <h3 className="text-base font-bold text-slate-900">Change Password</h3>
        </div>
        <form onSubmit={handlePasswordChange} className="space-y-4 max-w-md">
          <div>
            <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">Current Password</label>
            <input
              type="password"
              required
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              className="input-field"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold uppercase text-slate-600 mb-1">New Password</label>
            <input
              type="password"
              required
              minLength={8}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              placeholder="Min 8 chars, upper, lower, digit"
              className="input-field"
            />
          </div>
          <button type="submit" disabled={saving} className="btn-primary">
            {saving ? 'Updating...' : 'Update Password'}
          </button>
        </form>
      </div>
    </div>
  );
}
