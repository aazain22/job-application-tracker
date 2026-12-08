import { NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/useAuth'

const linkClass = ({ isActive }: { isActive: boolean }) =>
  `rounded-md px-3 py-2 text-sm font-medium ${
    isActive ? 'bg-indigo-600 text-white' : 'text-slate-600 hover:bg-slate-200'
  }`

export default function Layout() {
  const { user, logout } = useAuth()

  return (
    <div className="min-h-screen">
      <header className="border-b border-slate-200 bg-white">
        <nav className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <span className="text-lg font-semibold text-indigo-600">JobTracker</span>
          <div className="flex flex-wrap items-center gap-2">
            <NavLink to="/dashboard" className={linkClass}>Dashboard</NavLink>
            <NavLink to="/applications" end className={linkClass}>Applications</NavLink>
            <NavLink to="/jobs" className={linkClass}>Find Jobs</NavLink>
            <NavLink to="/applications/new" className={linkClass}>+ Add</NavLink>
            <span className="mx-2 hidden h-6 w-px bg-slate-200 sm:block" />
            <NavLink to="/profile" className={linkClass} title="Your profile">
              Hi, {user?.name.split(' ')[0]}
            </NavLink>
            <button
              onClick={logout} // ProtectedRoute then redirects to /login
              className="rounded-md px-3 py-2 text-sm font-medium text-slate-600 hover:bg-slate-200"
            >
              Log out
            </button>
          </div>
        </nav>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-8">
        <Outlet />
      </main>
    </div>
  )
}
