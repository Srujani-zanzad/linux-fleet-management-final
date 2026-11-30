import { useEffect, useState } from 'react';
import { getNodeCounts, getNodes, getTimeline, type NodeCountResponse, type NodeResponse, type TimelineEventResponse } from '../api/client';
import FleetSummary from '../components/FleetSummary';
import NodeList from '../components/NodeList';
import { formatRelativeTime } from '../utils/time';

export default function Dashboard() {
  const [nodeCounts, setNodeCounts] = useState<NodeCountResponse | null>(null);
  const [nodes, setNodes] = useState<NodeResponse[]>([]);
  const [timeline, setTimeline] = useState<TimelineEventResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;

    const load = async () => {
      try {
        setError(null);
        const [counts, nodePage, timelineItems] = await Promise.all([
          getNodeCounts(),
          getNodes(),
          getTimeline(),
        ]);

        if (!active) return;
        setNodeCounts(counts);
        setNodes(nodePage.content);
        setTimeline(timelineItems.slice().sort((a, b) => (b.timestamp ?? '').localeCompare(a.timestamp ?? '')));
      } catch (err) {
        if (!active) return;
        setError(err instanceof Error ? err.message : 'Unable to load fleet data.');
      } finally {
        if (active) setLoading(false);
      }
    };

    void load();
    const interval = window.setInterval(() => {
      void load();
    }, 5000);

    return () => {
      active = false;
      window.clearInterval(interval);
    };
  }, []);

  return (
    <div className="flex flex-col gap-6">
      {error ? (
        <div className="rounded-2xl border border-rose-700/40 bg-rose-950/40 p-4 text-sm text-rose-200">
          {error}
        </div>
      ) : null}

      <FleetSummary nodeCounts={nodeCounts} />
      
      <div className="grid gap-6 xl:grid-cols-[1.5fr_0.5fr]">
        <NodeList nodes={nodes} loading={loading} />
        
        <section className="rounded-3xl border border-slate-800 bg-slate-900/70 p-6">
          <div className="flex items-center justify-between">
            <h2 className="text-xl font-semibold">Recent Activity</h2>
            <span className="text-sm text-slate-400">Last 24h</span>
          </div>

          {timeline.length ? (
            <div className="mt-6 space-y-3">
              {timeline.map((event) => (
                <div key={event.eventId} className="rounded-2xl border border-slate-800 bg-slate-950/70 p-3">
                  <div className="flex items-center justify-between gap-3">
                    <span className="rounded-full border border-sky-500/30 bg-sky-500/10 px-2.5 py-1 text-[11px] font-medium uppercase tracking-[0.2em] text-sky-300">
                      {event.eventType}
                    </span>
                    <span className="text-xs text-slate-400">{formatRelativeTime(event.timestamp)}</span>
                  </div>
                  <p className="mt-2 text-sm font-medium text-slate-100">{event.hostname}</p>
                  <p className="mt-1 text-sm text-slate-400">{event.details}</p>
                </div>
              ))}
            </div>
          ) : (
            <div className="mt-8 rounded-2xl border border-dashed border-slate-700 p-6 text-center text-slate-400">
              No recent timeline events.
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
