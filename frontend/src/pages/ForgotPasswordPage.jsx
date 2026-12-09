import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { KeyRound, ArrowLeft } from 'lucide-react';
import { authApi, extractErrorMessage } from '../services/api';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      const data = await authApi.forgotPassword({ email });
      setResult(data);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-100 px-4 py-12">
      <div className="card w-full max-w-md p-6 sm:p-8 shadow-lg">
        <div className="flex items-center gap-2.5 text-navy-800 mb-4">
          <KeyRound className="h-6 w-6" />
          <h1 className="text-xl font-bold text-slate-900">Password Recovery</h1>
        </div>
        <p className="text-sm text-slate-600 mb-5">
          Enter your registered email to generate a time-limited password reset token.
        </p>

        {error && (
          <div className="mb-4 rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
            {error}
          </div>
        )}

        {result && (
          <div className="mb-5 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-900 space-y-2">
            <p className="font-semibold">{result.message}</p>
            {result.simulatedResetToken && (
              <div className="rounded-lg bg-white p-2.5 border border-emerald-200 font-mono text-xs break-all">
                Token: {result.simulatedResetToken}
              </div>
            )}
            <Link
              to={`/reset-password?token=${encodeURIComponent(result.simulatedResetToken || '')}`}
              className="inline-block font-semibold text-navy-700 hover:underline"
            >
              Proceed to Reset Password &rarr;
            </Link>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold uppercase tracking-wider text-slate-600 mb-1">
              Email Address
            </label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="input-field"
              placeholder="name@example.com"
            />
          </div>
          <button type="submit" disabled={loading} className="btn-primary w-full">
            {loading ? 'Generating Token...' : 'Request Reset Token'}
          </button>
        </form>

        <Link to="/login" className="mt-5 inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600 hover:text-navy-800">
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Sign In
        </Link>
      </div>
    </div>
  );
}
