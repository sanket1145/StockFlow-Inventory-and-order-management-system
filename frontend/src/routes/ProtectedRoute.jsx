import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '../context/authContext'

export default function ProtectedRoute({ adminOnly = false }) {
  const { isAuthenticated, isAdmin } = useAuth()
  const location = useLocation()

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  if (adminOnly && !isAdmin) {
    return <Navigate to="/dashboard" replace />
  }
  return <Outlet />
}
