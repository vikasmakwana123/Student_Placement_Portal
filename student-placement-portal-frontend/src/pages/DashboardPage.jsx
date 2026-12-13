import { AuthLayout } from '../components/organisms/AuthLayout'
import { AccountPanel } from '../components/organisms/AccountPanel'
import { useAuth } from '../auth/useAuth'
import { AdminDashboardPage } from './AdminDashboardPage'
import { CollegeDashboardPage } from './CollegeDashboardPage'
import { StudentDashboardPage } from './StudentDashboardPage'
import { CompanyDashboardPage } from './CompanyDashboardPage'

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
  if (user.role === 'COMPANY') {
    return <CompanyDashboardPage />
  }

  return (
    <AuthLayout>
      <AccountPanel user={user} />
    </AuthLayout>
  )
}
