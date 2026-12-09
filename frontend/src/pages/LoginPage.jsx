import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ShieldCheck, Mail, Lock, ArrowRight, Sparkles } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { extractErrorMessage } from '../services/api';

export default function LoginPage() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const user = await login(email, password);
      toast.success(`Welcome back, ${user.fullName}`);
      if (user.roles?.includes('ROLE_ADMIN')) {
        navigate('/admin');
      } else {
        navigate('/voter');
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid credentials.'));
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (role) => {
    if (role === 'admin') {
      setEmail('admin@election.local');
      setPassword('DemoAdmin!2026');
    } else {
      setEmail('alice.voter@election.local');
      setPassword('DemoVoter!2026');
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-slate-100 via-navy-50/40 to-slate-100 px-4 py-12">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <Link to="/" className="inline-flex items-center gap-2.5">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-navy-800 text-white shadow-md">
              <ShieldCheck className="h-6 w-6" />
            </div>
            <span className="text-2xl font-extrabold tracking-tight text-navy-950">CivicVote</span>
          </Link>
          <h1 className="mt-4 text-2xl font-bold text-slate-900">Sign in to your portal</h1>
          <p className="mt-1 text-sm text-slate-600">
            Role-based access for verified voters and election administrators
          </p>
        </div>

        <div className="card p-6 sm:p-8 shadow-lg">
          {error && (
            <div className="mb-5 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1.5">
                Email Address
              </label>
              <div className="relative">
                <Mail className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="name@example.com"
                  className="input-field pl-10"
                />
              </div>
            </div>

            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600">
                  Password
                </label>
                <Link to="/forgot-password" className="text-xs font-semibold text-navy-700 hover:underline">
                  Forgot password?
                </Link>
              </div>
              <div className="relative">
                <Lock className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
                <input
                  type="password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="input-field pl-10"
                />
              </div>
            </div>

            <button type="submit" disabled={submitting} className="btn-primary w-full py-2.5">
              {submitting ? 'Authenticating...' : 'Sign In'}
              <ArrowRight className="h-4 w-4" />
            </button>
          </form>

          {/* Local Demo Accounts Helper */}
          <div className="mt-6 rounded-xl border border-navy-100 bg-navy-50/60 p-4">
            <div className="flex items-center gap-1.5 text-xs font-bold text-navy-900">
              <Sparkles className="h-3.5 w-3.5 text-navy-700" />
              Local Demo Quick-Fill
            </div>
            <p className="mt-1 text-[11px] text-slate-600">
              Populate seeded local demonstration credentials (change in <code>.env</code> before deployment):
            </p>
            <div className="mt-3 grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => fillDemo('voter')}
                className="rounded-lg border border-navy-200 bg-white px-3 py-1.5 text-xs font-semibold text-navy-800 hover:bg-navy-50"
              >
                Demo Voter
              </button>
              <button
                type="button"
                onClick={() => fillDemo('admin')}
                className="rounded-lg border border-navy-200 bg-white px-3 py-1.5 text-xs font-semibold text-navy-800 hover:bg-navy-50"
              >
                Demo Admin
              </button>
            </div>
          </div>

          <p className="mt-6 text-center text-sm text-slate-600">
            New voter?{' '}
            <Link to="/register" className="font-semibold text-navy-700 hover:underline">
              Create a voter registration
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
