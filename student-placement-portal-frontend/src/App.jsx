import { Navigate, Route, Routes } from 'react-router-dom'
import { AdminLoginPage } from './pages/auth/login/AdminLoginPage'
import { CollegeLoginPage } from './pages/auth/login/CollegeLoginPage'
import { CompanyLoginPage } from './pages/auth/login/CompanyLoginPage'
import { StudentLoginPage } from './pages/auth/login/StudentLoginPage'
import { CollegeRegisterPage } from './pages/auth/register/CollegeRegisterPage'
import { CompanyRegisterPage } from './pages/auth/register/CompanyRegisterPage'
import { StudentRegisterPage } from './pages/auth/register/StudentRegisterPage'
import { ForgotPasswordPage } from './pages/auth/ForgotPasswordPage'
import { DashboardPage } from './pages/DashboardPage'
import { GuestRoute } from './pages/GuestRoute'
import { HomePage } from './pages/HomePage'
import { ProtectedRoute } from './pages/ProtectedRoute'

function App() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="/auth/login/student" element={<GuestRoute><StudentLoginPage /></GuestRoute>} />
      <Route path="/auth/login/college" element={<GuestRoute><CollegeLoginPage /></GuestRoute>} />
      <Route path="/auth/login/company" element={<GuestRoute><CompanyLoginPage /></GuestRoute>} />
      <Route path="/auth/login/admin" element={<GuestRoute><AdminLoginPage /></GuestRoute>} />
      <Route path="/auth/forgot-password/:role" element={<GuestRoute><ForgotPasswordPage /></GuestRoute>} />
      <Route path="/auth/register/student" element={<StudentRegisterPage />} />
      <Route path="/auth/register/college" element={<CollegeRegisterPage />} />
      <Route path="/auth/register/company" element={<CompanyRegisterPage />} />
      <Route path="/auth/register/admin" element={<Navigate to="/auth/login/admin" replace />} />
      <Route
        path="/dashboard/:role"
        element={(
          <ProtectedRoute>
            <DashboardPage />
          </ProtectedRoute>
        )}
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default App
