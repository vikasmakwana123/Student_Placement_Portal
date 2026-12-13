import { AuthLayout } from '../../components/organisms/AuthLayout'
import { RegistrationForm } from '../../components/organisms/RegistrationForm'

export function RegisterPage({ role }) {
  return (
    <AuthLayout>
      <RegistrationForm role={role} />
    </AuthLayout>
  )
}
