import { NodeCountResponse } from '../api/client';

function StatCard({ label, value, accent }: { label: string; value: string; accent: string }) {
  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/70 p-4 shadow-sm">
      <p className="text-sm text-slate-400">{label}</p>
      <p className={`mt-2 text-2xl font-semibold ${accent}`}>{value}</p>
    </div>
  );
}

export default function FleetSummary({ nodeCounts }: { nodeCounts: NodeCountResponse | null }) {
  return (
    <section className="grid gap-4 md:grid-cols-3">
      <StatCard label="Total" value={nodeCounts ? String(nodeCounts.total) : '—'} accent="text-slate-100" />
      <StatCard label="Online" value={nodeCounts ? String(nodeCounts.online) : '—'} accent="text-emerald-400" />
      <StatCard label="Offline" value={nodeCounts ? String(nodeCounts.offline) : '—'} accent="text-rose-400" />
    </section>
  );
}
