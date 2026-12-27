import { Navigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'

export function GuestRoute({ children }) {
  const { user } = useAuth()

  if (user?.role) return <Navigate to={`/dashboard/${user.role.toLowerCase()}`} replace />
  return children
}
