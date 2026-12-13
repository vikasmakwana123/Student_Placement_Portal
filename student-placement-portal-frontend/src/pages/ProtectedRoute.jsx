import { Navigate, useParams } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'

const roleSlugs = ['student', 'college', 'company', 'admin']

export function ProtectedRoute({ children }) {
  const { user, loading } = useAuth()
  const { role } = useParams()

  if (loading) return <main className="loading-screen" aria-label="Restoring session"><span /></main>
  if (!roleSlugs.includes(role)) return <Navigate to="/" replace />
  if (!user) return <Navigate to={`/auth/login/${role}`} replace />

  const currentRole = user.role?.toLowerCase()
  if (currentRole !== role) return <Navigate to={`/dashboard/${currentRole}`} replace />
  return children
}
