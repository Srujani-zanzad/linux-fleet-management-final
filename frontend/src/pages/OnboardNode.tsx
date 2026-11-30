import { useState } from 'react';
import { onboardNode, type NodeOnboardingRequest, type OnboardingResult } from '../api/client';
import { Loader2, CheckCircle2, XCircle } from 'lucide-react';

export default function OnboardNode() {
  const [formData, setFormData] = useState<NodeOnboardingRequest>({
    hostname: '',
    ipAddress: '',
    sshPort: 22,
    sshUsername: '',
    sshPassword: '',
    sshPrivateKey: '',
  });

  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<OnboardingResult | null>(null);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setResult(null);
    setError(null);

    try {
      const res = await onboardNode(formData);
      setResult(res);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'An error occurred during onboarding.');
    } finally {
      setLoading(false);
    }
  };

  const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: name === 'sshPort' ? parseInt(value) || 22 : value,
    }));
  };

  return (
    <div className="mx-auto max-w-3xl">
      <div className="rounded-3xl border border-slate-800 bg-slate-900/70 p-6">
        <h2 className="text-xl font-semibold mb-6">Onboard New Node</h2>

        <form onSubmit={handleSubmit} className="space-y-6">
          <div className="grid gap-6 md:grid-cols-2">
            <div>
              <label className="block text-sm font-medium text-slate-300">Hostname</label>
              <input
                required
                name="hostname"
                value={formData.hostname}
                onChange={handleChange}
                className="mt-1 block w-full rounded-xl border border-slate-700 bg-slate-950 p-2.5 text-slate-100 placeholder-slate-500 focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500"
                placeholder="e.g. worker-01"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-300">IP Address</label>
              <input
                required
                name="ipAddress"
                value={formData.ipAddress}
                onChange={handleChange}
                className="mt-1 block w-full rounded-xl border border-slate-700 bg-slate-950 p-2.5 text-slate-100 placeholder-slate-500 focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500"
                placeholder="e.g. 192.168.1.50"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-300">SSH Port</label>
              <input
                type="number"
                required
                name="sshPort"
                value={formData.sshPort}
                onChange={handleChange}
                className="mt-1 block w-full rounded-xl border border-slate-700 bg-slate-950 p-2.5 text-slate-100 placeholder-slate-500 focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-300">SSH Username</label>
              <input
                required
                name="sshUsername"
                value={formData.sshUsername}
                onChange={handleChange}
                className="mt-1 block w-full rounded-xl border border-slate-700 bg-slate-950 p-2.5 text-slate-100 placeholder-slate-500 focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500"
                placeholder="e.g. ubuntu"
              />
            </div>
          </div>

          <div className="rounded-2xl border border-slate-800 bg-slate-950/50 p-4">
            <p className="mb-4 text-sm text-slate-400">Authentication (Provide one)</p>
            <div className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-slate-300">SSH Password</label>
                <input
                  type="password"
                  name="sshPassword"
                  value={formData.sshPassword}
                  onChange={handleChange}
                  className="mt-1 block w-full rounded-xl border border-slate-700 bg-slate-950 p-2.5 text-slate-100 placeholder-slate-500 focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500"
                  placeholder="Password"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-300">OR SSH Private Key</label>
                <textarea
                  name="sshPrivateKey"
                  value={formData.sshPrivateKey}
                  onChange={handleChange}
                  rows={4}
                  className="mt-1 block w-full rounded-xl border border-slate-700 bg-slate-950 p-2.5 text-slate-100 placeholder-slate-500 focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500 font-mono text-xs"
                  placeholder="-----BEGIN RSA PRIVATE KEY-----..."
                />
              </div>
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="flex w-full items-center justify-center gap-2 rounded-xl bg-sky-500 px-4 py-3 font-semibold text-white transition hover:bg-sky-400 disabled:opacity-50"
          >
            {loading ? <Loader2 className="h-5 w-5 animate-spin" /> : null}
            {loading ? 'Onboarding in progress...' : 'Start Onboarding'}
          </button>
        </form>

        {error && (
          <div className="mt-6 rounded-2xl border border-rose-700/40 bg-rose-950/40 p-4 text-sm text-rose-200">
            {error}
          </div>
        )}

        {result && (
          <div className={`mt-6 rounded-2xl border p-6 ${result.status === 'SUCCESS' ? 'border-emerald-500/30 bg-emerald-500/5' : 'border-rose-500/30 bg-rose-500/5'}`}>
            <div className="flex items-center gap-3 mb-4">
              {result.status === 'SUCCESS' ? (
                <CheckCircle2 className="h-6 w-6 text-emerald-500" />
              ) : (
                <XCircle className="h-6 w-6 text-rose-500" />
              )}
              <h3 className={`text-lg font-semibold ${result.status === 'SUCCESS' ? 'text-emerald-400' : 'text-rose-400'}`}>
                Onboarding {result.status === 'SUCCESS' ? 'Successful' : 'Failed'}
              </h3>
            </div>
            
            <div className="rounded-xl bg-slate-950 p-4 font-mono text-sm text-slate-300 overflow-x-auto">
              {result.log.map((line, i) => (
                <div key={i} className="mb-1">
                  <span className="text-slate-500">[{new Date().toISOString().split('T')[1].slice(0,8)}]</span> {line}
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
