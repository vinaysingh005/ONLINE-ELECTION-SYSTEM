import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ShieldCheck, UserPlus } from 'lucide-react';
import { authApi, extractErrorMessage } from '../services/api';
import { useToast } from '../context/ToastContext';

export default function RegisterPage() {
  const toast = useToast();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    confirmPassword: '',
    dateOfBirth: '',
    nationalIdLast4: '',
    phone: '',
    address: '',
  });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const update = (field) => (e) => setForm((prev) => ({ ...prev, [field]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setSubmitting(true);
    try {
      const res = await authApi.register({
        fullName: form.fullName,
        email: form.email,
        password: form.password,
        dateOfBirth: form.dateOfBirth,
        nationalIdLast4: form.nationalIdLast4,
        phone: form.phone,
        address: form.address,
      });
      toast.success(`Registration submitted! Your Voter ID is ${res.voterIdNumber}.`);
      navigate('/login');
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to complete registration.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-100 px-4 py-10">
      <div className="w-full max-w-xl">
        <div className="text-center mb-6">
          <Link to="/" className="inline-flex items-center gap-2">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-navy-800 text-white">
              <ShieldCheck className="h-6 w-6" />
            </div>
            <span className="text-2xl font-extrabold text-navy-950">CivicVote</span>
          </Link>
          <h1 className="mt-3 text-2xl font-bold text-slate-900">Voter Registration</h1>
          <p className="mt-1 text-sm text-slate-600">
            Your unique Voter ID will be issued upon registration and verified by an election officer.
          </p>
        </div>

        <div className="card p-6 sm:p-8 shadow-lg">
          {error && (
            <div className="mb-5 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
                Full Legal Name *
              </label>
              <input
                type="text"
                required
                value={form.fullName}
                onChange={update('fullName')}
                placeholder="e.g., Jordan Taylor"
                className="input-field"
              />
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
                Email Address *
              </label>
              <input
                type="email"
                required
                value={form.email}
                onChange={update('email')}
                placeholder="jordan.taylor@example.com"
                className="input-field"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
                Date of Birth (18+) *
              </label>
              <input
                type="date"
                required
                value={form.dateOfBirth}
                onChange={update('dateOfBirth')}
                className="input-field"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
                National ID (Last 4 Digits) *
              </label>
              <input
                type="text"
                required
                maxLength={4}
                pattern="\d{4}"
                value={form.nationalIdLast4}
                onChange={update('nationalIdLast4')}
                placeholder="4821"
                className="input-field"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
                Password *
              </label>
              <input
                type="password"
                required
                minLength={8}
                value={form.password}
                onChange={update('password')}
                placeholder="Min 8 chars, upper, lower, digit"
                className="input-field"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
                Confirm Password *
              </label>
              <input
                type="password"
                required
                value={form.confirmPassword}
                onChange={update('confirmPassword')}
                placeholder="Re-enter password"
                className="input-field"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
                Phone Number
              </label>
              <input
                type="tel"
                value={form.phone}
                onChange={update('phone')}
                placeholder="+1-555-0199"
                className="input-field"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
                District / Address
              </label>
              <input
                type="text"
                value={form.address}
                onChange={update('address')}
                placeholder="Campus District 4"
                className="input-field"
              />
            </div>

            <div className="sm:col-span-2 pt-2">
              <button type="submit" disabled={submitting} className="btn-primary w-full py-2.5">
                <UserPlus className="h-4 w-4" />
                {submitting ? 'Submitting Registration...' : 'Register as Voter'}
              </button>
            </div>
          </form>

          <p className="mt-6 text-center text-sm text-slate-600">
            Already registered?{' '}
            <Link to="/login" className="font-semibold text-navy-700 hover:underline">
              Sign in here
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
