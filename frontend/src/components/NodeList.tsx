import { Link } from 'react-router-dom';
import { NodeResponse } from '../api/client';
import { formatRelativeTime } from '../utils/time';

interface NodeListProps {
  nodes: NodeResponse[];
  loading: boolean;
}

export default function NodeList({ nodes, loading }: NodeListProps) {
  const emptyState = !loading && nodes.length === 0;

  return (
    <section>
      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">Nodes</h2>
        <span className="text-sm text-slate-400">{loading ? 'Refreshing...' : `${nodes.length} visible`}</span>
      </div>

      {loading && !nodes.length ? (
        <div className="rounded-2xl border border-slate-800 bg-slate-900/70 p-8 text-center text-slate-300">
          Loading fleet inventory...
        </div>
      ) : null}

      {emptyState ? (
        <div className="rounded-2xl border border-dashed border-slate-700 bg-slate-900/70 p-8 text-center text-slate-300">
          No nodes have registered yet.
        </div>
      ) : null}

      {!loading && !emptyState ? (
        <div className="grid gap-4 lg:grid-cols-2 xl:grid-cols-3">
          {nodes.map((node) => (
            <Link
              key={node.nodeId}
              to={`/nodes/${node.nodeId}`}
              className="rounded-2xl border border-slate-800 bg-slate-900/70 p-5 text-left shadow-sm transition hover:border-sky-500 hover:bg-slate-800 block"
            >
              <div className="flex items-start justify-between gap-3">
                <div>
                  <p className="text-sm font-semibold text-slate-100">{node.hostname}</p>
                  <p className="mt-1 text-xs text-slate-400">{node.nodeId}</p>
                </div>
                <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${node.status === 'ONLINE' ? 'bg-emerald-500/15 text-emerald-400' : 'bg-rose-500/15 text-rose-400'}`}>
                  {node.status}
                </span>
              </div>

              <div className="mt-4 space-y-2 text-sm text-slate-300">
                <div className="flex items-center justify-between">
                  <span className="text-slate-400">IP</span>
                  <span>{node.ipAddress}</span>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-slate-400">OS</span>
                  <span>{node.osInfo || 'Unknown'}</span>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-slate-400">Last seen</span>
                  <span>{formatRelativeTime(node.lastHeartbeat)}</span>
                </div>
              </div>
            </Link>
          ))}
        </div>
      ) : null}
    </section>
  );
}
