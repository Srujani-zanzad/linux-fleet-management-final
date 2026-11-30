import { Link, Outlet } from 'react-router-dom';
import { Server, Plus, LayoutDashboard } from 'lucide-react';

export default function Layout() {
  return (
    <div className="min-h-screen bg-slate-950 px-4 py-8 text-slate-100 sm:px-6 lg:px-8">
      <div className="mx-auto flex max-w-7xl flex-col gap-6">
        <header className="rounded-3xl border border-slate-800 bg-gradient-to-br from-slate-900 to-slate-800 p-6 shadow-2xl flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <Server className="h-8 w-8 text-sky-400" />
            <div>
              <p className="text-sm uppercase tracking-[0.3em] text-sky-400">Fleet Management</p>
              <h1 className="text-2xl font-semibold">Live node health and activity</h1>
            </div>
          </div>
          <nav className="flex items-center gap-3">
            <Link to="/" className="flex items-center gap-2 rounded-full border border-slate-700 bg-slate-900/70 px-4 py-2 text-sm text-slate-300 transition hover:bg-slate-800 hover:text-white">
              <LayoutDashboard className="h-4 w-4" />
              Dashboard
            </Link>
            <Link to="/nodes/onboard" className="flex items-center gap-2 rounded-full bg-sky-500/20 border border-sky-500/30 px-4 py-2 text-sm text-sky-300 transition hover:bg-sky-500/30 hover:text-sky-200">
              <Plus className="h-4 w-4" />
              Onboard Node
            </Link>
          </nav>
        </header>
        
        <main>
          <Outlet />
        </main>
      </div>
    </div>
  );
}
