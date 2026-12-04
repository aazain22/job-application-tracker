import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from './useAuth'

// Sends logged-out users to /login, remembering where they were going.
export function ProtectedRoute() {
  const { user } = useAuth()
  const location = useLocation()
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return <Outlet />
}

// Sends logged-in users away from /login and /register: back to the page they
// were trying to open, or the dashboard. This is also what redirects after a
// successful login/sign-up, so there is only one redirect and no race.
export function GuestRoute() {
  const { user } = useAuth()
  const location = useLocation()
  if (user) {
    const from = (location.state as { from?: string } | null)?.from ?? '/dashboard'
    return <Navigate to={from} replace />
  }
  return <Outlet />
}
