import { Link, Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { Empty } from '../components/ui'

export default function ProtectedRoute({ owner = false }) {
  const { profile, loading } = useAuth()
  const location = useLocation()
  if (loading) return <p role="status">Loading your account…</p>
  if (!profile) return <Navigate to="/login" state={{ from: location.pathname + location.search }} replace />
  if (owner && profile.role !== 'OWNER') return <Empty title="An owner account is required">
    <Link to="/">Browse stays</Link>
  </Empty>
  return <Outlet />
}
