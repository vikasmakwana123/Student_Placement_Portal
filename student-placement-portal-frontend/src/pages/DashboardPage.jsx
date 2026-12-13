import { AuthLayout } from '../components/organisms/AuthLayout'
import { AccountPanel } from '../components/organisms/AccountPanel'
import { useAuth } from '../auth/useAuth'
import { AdminDashboardPage } from './AdminDashboardPage'
import { CollegeDashboardPage } from './CollegeDashboardPage'
import { StudentDashboardPage } from './StudentDashboardPage'

export function DashboardPage() {
  const { user } = useAuth()
  if (user.role === 'ADMIN') {
    return <AdminDashboardPage />
  }
  if (user.role === 'COLLEGE') {
    return <CollegeDashboardPage />
  }
  if (user.role === 'STUDENT') {
    return <StudentDashboardPage />
  }

  return (
    <AuthLayout>
      <AccountPanel user={user} />
    </AuthLayout>
  )
}
