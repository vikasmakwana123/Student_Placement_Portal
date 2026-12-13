import { useLocation } from 'react-router-dom'
import { AuthLayout } from '../../components/organisms/AuthLayout'
import { LoginForm } from '../../components/organisms/LoginForm'

export function LoginPage({ role }) {
  const location = useLocation()
  return (
    <AuthLayout>
      <LoginForm role={role} notice={location.state?.notice} />
    </AuthLayout>
  )
}
