import { Navigate, Route, Routes, useLocation } from 'react-router'
import { GuestRoute, ProtectedRoute } from './auth/ProtectedRoute'
import Layout from './components/Layout'
import ApplicationForm from './pages/ApplicationForm'
import Applications from './pages/Applications'
import Dashboard from './pages/Dashboard'
import Jobs from './pages/Jobs'
import Login from './pages/Login'
import NotFound from './pages/NotFound'
import Profile from './pages/Profile'
import Register from './pages/Register'

function App() {
  return (
    <Routes>
      {/* Only for logged-out users */}
      <Route element={<GuestRoute />}>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
      </Route>

      {/* Only for logged-in users (shared navbar) */}
      <Route element={<ProtectedRoute />}>
        <Route element={<Layout />}>
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="/dashboard" element={<Dashboard />} />
          <Route path="/applications" element={<Applications />} />
          <Route path="/applications/new" element={<NewApplicationForm />} />
          <Route path="/applications/:id/edit" element={<ApplicationForm />} />
          <Route path="/jobs" element={<Jobs />} />
          <Route path="/profile" element={<Profile />} />
        </Route>
      </Route>

      <Route path="*" element={<NotFound />} />
    </Routes>
  )
}

// A fresh form on every visit: clicking "+ Add" while a "Track it" form is open clears the pre-filled values.
function NewApplicationForm() {
  return <ApplicationForm key={useLocation().key} />
}

export default App
