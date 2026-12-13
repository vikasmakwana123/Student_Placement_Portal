import { AuthLayout } from '../components/organisms/AuthLayout'
import { AccountPanel } from '../components/organisms/AccountPanel'
import { useAuth } from '../auth/useAuth'
import { AdminDashboardPage } from './AdminDashboardPage'

export function DashboardPage() {
  const { user } = useAuth()
  if (user.role === 'ADMIN') {
    return <AdminDashboardPage />
  }

  return (
    <AuthLayout>
      <AccountPanel user={user} />
    </AuthLayout>
  )
}
