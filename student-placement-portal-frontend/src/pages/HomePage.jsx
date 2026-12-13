import { Link, Navigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { AuthLayout } from '../components/organisms/AuthLayout'

const roles = [
  { slug: 'student', label: 'Student', description: 'Find opportunities and build your career.' },
  { slug: 'college', label: 'College', description: 'Connect your students with employers.' },
  { slug: 'company', label: 'Company', description: 'Meet emerging talent and hire.' },
  { slug: 'admin', label: 'Administrator', description: 'Manage the placement portal.' },
]

export function HomePage() {
  const { user, loading } = useAuth()
  if (loading) return <main className="loading-screen" aria-label="Restoring session"><span /></main>
  if (user?.role) return <Navigate to={`/dashboard/${user.role.toLowerCase()}`} replace />

  return (
    <AuthLayout>
      <div className="form-content landing-content">
        <div className="form-heading">
          <span className="eyebrow form-eyebrow">CAMPUSCONNECT</span>
          <h2>Start with your role</h2>
          <p>Sign in or create an account to continue.</p>
        </div>
        <div className="role-cards">
          {roles.map((role) => (
            <Link className="role-card" key={role.slug} to={`/auth/login/${role.slug}`}>
              <span><strong>{role.label}</strong><small>{role.description}</small></span>
              <span className="role-card-arrow" aria-hidden="true">→</span>
            </Link>
          ))}
        </div>
      </div>
    </AuthLayout>
  )
}
