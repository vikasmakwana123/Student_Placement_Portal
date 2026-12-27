import { Navigate, useParams } from 'react-router-dom'
import { AuthLayout } from '../../components/organisms/AuthLayout'
import { ForgotPasswordForm } from '../../components/organisms/ForgotPasswordForm'

export function ForgotPasswordPage() {
  const { role } = useParams()
  if (!['student', 'college', 'company'].includes(role)) return <Navigate to="/" replace />

  return (
    <AuthLayout>
      <ForgotPasswordForm key={role} role={role} />
    </AuthLayout>
  )
}
