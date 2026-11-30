import { useEffect, useState, useMemo } from 'react';
import { useParams } from 'react-router-dom';
import {
  getNodes,
  getMetrics,
  getMetricsSummary,
  getActionHistory,
  restartAgent,
  rebootNode,
  runCommand,
  type NodeResponse,
  type MetricsSnapshotResponse,
  type MetricsSummaryResponse,
  type NodeAction,
} from '../api/client';
import { formatRelativeTime } from '../utils/time';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';
import { Play, RotateCcw, Power, Loader2 } from 'lucide-react';

const ALLOWED_COMMANDS = ['df -h', 'uptime', 'free -m', 'systemctl status fleet-agent'];

export default function NodeDetail() {
  const { id } = useParams<{ id: string }>();
  
  const [node, setNode] = useState<NodeResponse | null>(null);
  const [summary, setSummary] = useState<MetricsSummaryResponse | null>(null);
  const [metrics, setMetrics] = useState<MetricsSnapshotResponse[]>([]);
  const [actions, setActions] = useState<NodeAction[]>([]);
  
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  
  const [actionLoading, setActionLoading] = useState(false);
  const [selectedCommand, setSelectedCommand] = useState(ALLOWED_COMMANDS[0]);

  const loadData = async () => {
    if (!id) return;
    try {
      const [nodePage, summaryData, metricsPage, actionsData] = await Promise.all([
        getNodes(), // In a real app we'd fetch a single node by ID, but reuse existing getNodes
        getMetricsSummary(id),
        getMetrics(id),
        getActionHistory(id).catch(() => []), // gracefully handle if backend isn't ready
      ]);
      
      const foundNode = nodePage.content.find(n => n.nodeId === id) || null;
      setNode(foundNode);
      setSummary(summaryData);
      
      // Sort metrics ascending by time for the chart
      const sortedMetrics = [...metricsPage.content].sort((a, b) => 
        (a.collectedAt || '').localeCompare(b.collectedAt || '')
      );
      setMetrics(sortedMetrics);
      setActions(actionsData);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load node details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadData();
    const interval = setInterval(() => void loadData(), 5000);
    return () => clearInterval(interval);
  }, [id]);

  const handleAction = async (type: 'restart' | 'reboot' | 'command') => {
    if (!id) return;
    setActionLoading(true);
    try {
      if (type === 'restart') await restartAgent(id);
      else if (type === 'reboot') await rebootNode(id);
      else if (type === 'command') await runCommand(id, { command: selectedCommand });
    } catch (err) {
      alert(err instanceof Error ? err.message : 'Action failed');
    } finally {
      await loadData();
      setActionLoading(false);
    }
  };

  const chartData = useMemo(() => {
    return metrics.map(m => ({
      time: m.collectedAt ? new Date(m.collectedAt).toLocaleTimeString() : '',
      cpu: m.cpuUsagePercent || 0,
      memory: m.memoryUsagePercent || 0,
      disk: m.diskUsagePercent || 0,
    }));
  }, [metrics]);

  if (error) {
    return <div className="text-center py-12 text-rose-400">Error: {error}</div>;
  }

  if (loading && !node) {
    return <div className="text-center py-12 text-slate-400">Loading node details...</div>;
  }

  if (!node) {
    return <div className="text-center py-12 text-rose-400">Node not found.</div>;
  }

  return (
    <div className="grid gap-6 xl:grid-cols-[1fr_400px]">
      <div className="space-y-6">
        <section className="rounded-3xl border border-slate-800 bg-slate-900/70 p-6">
          <div className="flex items-center justify-between mb-6">
            <div>
              <h2 className="text-2xl font-semibold">{node.hostname}</h2>
              <p className="text-sm text-slate-400">{node.nodeId}</p>
            </div>
            <span className={`rounded-full px-3 py-1 text-sm font-medium ${node.status === 'ONLINE' ? 'bg-emerald-500/15 text-emerald-400' : 'bg-rose-500/15 text-rose-400'}`}>
              {node.status}
            </span>
          </div>

          <div className="grid grid-cols-3 gap-4 mb-8">
            <div className="rounded-xl border border-slate-800 bg-slate-950 p-4">
              <p className="text-xs text-slate-500 uppercase tracking-wider">CPU Usage</p>
              <p className="text-2xl font-semibold mt-1">{summary?.latestCpu ?? 0}%</p>
            </div>
            <div className="rounded-xl border border-slate-800 bg-slate-950 p-4">
              <p className="text-xs text-slate-500 uppercase tracking-wider">Memory</p>
              <p className="text-2xl font-semibold mt-1">{summary?.latestMemoryPercent ?? 0}%</p>
            </div>
            <div className="rounded-xl border border-slate-800 bg-slate-950 p-4">
              <p className="text-xs text-slate-500 uppercase tracking-wider">Disk</p>
              <p className="text-2xl font-semibold mt-1">{summary?.latestDiskPercent ?? 0}%</p>
            </div>
          </div>

          <div className="h-72 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={chartData} margin={{ top: 5, right: 20, bottom: 5, left: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                <XAxis dataKey="time" stroke="#475569" fontSize={12} />
                <YAxis stroke="#475569" fontSize={12} domain={[0, 100]} />
                <Tooltip 
                  contentStyle={{ backgroundColor: '#0f172a', borderColor: '#1e293b', borderRadius: '0.5rem' }}
                  itemStyle={{ color: '#f1f5f9' }}
                />
                <Line type="monotone" dataKey="cpu" stroke="#38bdf8" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="memory" stroke="#34d399" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="disk" stroke="#fbbf24" strokeWidth={2} dot={false} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </section>

        <section className="rounded-3xl border border-slate-800 bg-slate-900/70 p-6">
          <h3 className="text-lg font-semibold mb-4">Audit Log</h3>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm text-slate-300">
              <thead className="border-b border-slate-800 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Time</th>
                  <th className="px-4 py-3">Action</th>
                  <th className="px-4 py-3">User</th>
                  <th className="px-4 py-3">Result</th>
                </tr>
              </thead>
              <tbody>
                {actions.map(action => (
                  <tr key={action.id} className="border-b border-slate-800/50 hover:bg-slate-800/50">
                    <td className="px-4 py-3 whitespace-nowrap">{formatRelativeTime(action.timestamp)}</td>
                    <td className="px-4 py-3 font-mono text-xs">{action.action === 'RUN_COMMAND' ? action.command : action.action}</td>
                    <td className="px-4 py-3">{action.requestedBy}</td>
                    <td className="px-4 py-3">
                      <span className={`px-2 py-1 rounded text-xs ${action.result === 'SUCCESS' ? 'bg-emerald-500/10 text-emerald-400' : 'bg-rose-500/10 text-rose-400'}`}>
                        {action.result}
                      </span>
                    </td>
                  </tr>
                ))}
                {actions.length === 0 && (
                  <tr>
                    <td colSpan={4} className="px-4 py-8 text-center text-slate-500">No actions recorded</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <div className="space-y-6">
        <div className="rounded-3xl border border-slate-800 bg-slate-900/70 p-6">
          <h3 className="text-lg font-semibold mb-4 text-sky-400">Management Actions</h3>
          <div className="space-y-4">
            <button
              disabled={actionLoading}
              onClick={() => handleAction('restart')}
              className="flex w-full items-center justify-between gap-3 rounded-xl border border-slate-700 bg-slate-800 p-4 transition hover:border-sky-500 hover:bg-slate-700 disabled:opacity-50"
            >
              <div className="flex items-center gap-3">
                <RotateCcw className="h-5 w-5 text-slate-400" />
                <span className="font-medium text-slate-200">Restart Agent</span>
              </div>
            </button>
            
            <button
              disabled={actionLoading}
              onClick={() => handleAction('reboot')}
              className="flex w-full items-center justify-between gap-3 rounded-xl border border-slate-700 bg-slate-800 p-4 transition hover:border-rose-500 hover:bg-slate-700 disabled:opacity-50"
            >
              <div className="flex items-center gap-3">
                <Power className="h-5 w-5 text-rose-400" />
                <span className="font-medium text-slate-200">Reboot Node</span>
              </div>
            </button>

            <div className="rounded-xl border border-slate-700 bg-slate-800 p-4">
              <label className="mb-2 flex items-center gap-2 text-sm font-medium text-slate-300">
                <Play className="h-4 w-4" /> Run Allowed Command
              </label>
              <select
                value={selectedCommand}
                onChange={(e) => setSelectedCommand(e.target.value)}
                className="mb-3 w-full rounded-lg border border-slate-600 bg-slate-900 p-2 text-sm text-slate-200 focus:border-sky-500 focus:outline-none"
              >
                {ALLOWED_COMMANDS.map(cmd => (
                  <option key={cmd} value={cmd}>{cmd}</option>
                ))}
              </select>
              <button
                disabled={actionLoading}
                onClick={() => handleAction('command')}
                className="w-full rounded-lg bg-sky-600 py-2 text-sm font-semibold text-white transition hover:bg-sky-500 disabled:opacity-50"
              >
                Execute
              </button>
            </div>
          </div>
          {actionLoading && (
            <div className="mt-4 flex items-center justify-center gap-2 text-sm text-sky-400">
              <Loader2 className="h-4 w-4 animate-spin" /> Executing via SSH...
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
