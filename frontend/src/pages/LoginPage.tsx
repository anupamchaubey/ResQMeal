import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Leaf, Lock, Mail, UserPlus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { UserRole } from '../types';

export const LoginPage: React.FC = () => {
  const { login, register } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [organizationName, setOrganizationName] = useState('');
  const [role, setRole] = useState<UserRole>('DONOR');
  const [waiverAccepted, setWaiverAccepted] = useState(true);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const redirectByRole = (r: UserRole) => {
    if (r === 'DONOR') navigate('/donor');
    else if (r === 'NGO') navigate('/ngo');
    else if (r === 'COURIER') navigate('/courier');
    else navigate('/admin');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      if (mode === 'login') {
        const res = await login(email, password);
        redirectByRole(res.role);
      } else {
        const res = await register({
          email,
          password,
          fullName,
          organizationName,
          role,
          waiverAccepted,
        });
        redirectByRole(res.role);
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Authentication failed. Check your credentials.');
    } finally {
      setLoading(false);
    }
  };

  const quickLogin = async (demoEmail: string) => {
    setEmail(demoEmail);
    setPassword('ResQMeal@2026');
    setError('');
    setLoading(true);
    try {
      const res = await login(demoEmail, 'ResQMeal@2026');
      redirectByRole(res.role);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Demo login failed.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-md mx-auto mt-8 bg-white rounded-2xl border border-slate-200 shadow-sm p-6 sm:p-8 space-y-6">
      <div className="text-center space-y-1">
        <div className="inline-flex p-2.5 rounded-xl bg-emerald-50 text-emerald-700 mb-2">
          <Leaf className="w-6 h-6" />
        </div>
        <h1 className="text-2xl font-bold text-slate-900">
          {mode === 'login' ? 'Sign in to ResQMeal' : 'Join the ResQMeal Network'}
        </h1>
        <p className="text-sm text-slate-500">
          {mode === 'login' ? 'Access your stakeholder workspace' : 'Register as a Donor, NGO, or Courier'}
        </p>
      </div>

      <div className="flex rounded-lg bg-slate-100 p-1 text-sm font-medium">
        <button
          type="button"
          onClick={() => setMode('login')}
          className={`flex-1 py-1.5 rounded-md transition ${mode === 'login' ? 'bg-white shadow text-slate-900' : 'text-slate-600'}`}
        >
          Sign In
        </button>
        <button
          type="button"
          onClick={() => setMode('register')}
          className={`flex-1 py-1.5 rounded-md transition ${mode === 'register' ? 'bg-white shadow text-slate-900' : 'text-slate-600'}`}
        >
          Register
        </button>
      </div>

      {error && (
        <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        {mode === 'register' && (
          <>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Role</label>
              <select
                value={role}
                onChange={(e) => setRole(e.target.value as UserRole)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
              >
                <option value="DONOR">Commercial Donor (Restaurant / Supermarket)</option>
                <option value="NGO">NGO / Community Shelter</option>
                <option value="COURIER">Courier / Volunteer Driver</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
              <input
                type="text"
                required
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="Jane Doe"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Organization Name</label>
              <input
                type="text"
                required
                value={organizationName}
                onChange={(e) => setOrganizationName(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                placeholder="Green Bistro / Hope Kitchen"
              />
            </div>
          </>
        )}

        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">Email</label>
          <div className="relative">
            <Mail className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full rounded-lg border border-slate-300 pl-9 pr-3 py-2 text-sm"
              placeholder="donor@resqmeal.org"
            />
          </div>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-700 mb-1">Password</label>
          <div className="relative">
            <Lock className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
            <input
              type="password"
              required
              minLength={6}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full rounded-lg border border-slate-300 pl-9 pr-3 py-2 text-sm"
              placeholder="••••••••"
            />
          </div>
        </div>

        {mode === 'register' && role === 'DONOR' && (
          <label className="flex items-start gap-2 text-xs text-slate-600">
            <input
              type="checkbox"
              checked={waiverAccepted}
              onChange={(e) => setWaiverAccepted(e.target.checked)}
              className="mt-0.5 rounded border-slate-300 text-emerald-600"
            />
            I accept the Good Samaritan digital food-donation liability waiver.
          </label>
        )}

        <button
          type="submit"
          disabled={loading}
          className="w-full py-2.5 rounded-xl bg-emerald-600 text-white font-semibold text-sm hover:bg-emerald-700 disabled:opacity-50 transition flex items-center justify-center gap-2"
        >
          {mode === 'register' && <UserPlus className="w-4 h-4" />}
          {loading ? 'Processing...' : mode === 'login' ? 'Sign In' : 'Create Account'}
        </button>
      </form>

      {mode === 'login' && (
        <div className="pt-4 border-t border-slate-200 space-y-2">
          <p className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Quick Pilot Demo Sign-In</p>
          <div className="grid grid-cols-2 gap-2">
            {[
              { label: 'Donor Demo', email: 'donor@resqmeal.org' },
              { label: 'NGO Demo', email: 'ngo@resqmeal.org' },
              { label: 'Courier Demo', email: 'courier@resqmeal.org' },
              { label: 'Admin Demo', email: 'admin@resqmeal.org' },
            ].map((d) => (
              <button
                key={d.email}
                type="button"
                disabled={loading}
                onClick={() => quickLogin(d.email)}
                className="px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-medium text-slate-700 hover:bg-emerald-50 hover:border-emerald-300 hover:text-emerald-800 transition"
              >
                {d.label}
              </button>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
