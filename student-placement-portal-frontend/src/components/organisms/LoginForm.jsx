import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'
import { Button } from '../atoms/Button'
import { AlertMessage } from '../molecules/AlertMessage'
import { AuthRoleLinks } from '../molecules/AuthRoleLinks'

const roleLabels = {
  student: 'Student',
  college: 'College',
  company: 'Company',
  admin: 'Administrator',
}

export function LoginForm({ role, notice }) {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [toast, setToast] = useState(notice || '')
  const [toastType, setToastType] = useState(notice ? 'notice' : 'error')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!toast) return undefined
    const timeoutId = window.setTimeout(() => setToast(''), 6000)
    return () => window.clearTimeout(timeoutId)
  }, [toast])

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setToast('')
    setToastType('error')
    setBusy(true)
    try {
      await login({ email: email.trim(), password, role: role.toUpperCase() })
      navigate(`/dashboard/${role}`)
    } catch (requestError) {
      const errorCode = requestError.cause?.response?.data?.errorCode
      if (role === 'college' && errorCode === 'ERR_COLLEGE_NOT_APPROVED') {
        setToast(requestError.message)
        setToastType('error')
      } else {
        setError(requestError.message)
      }
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="form-content">
      <div className="form-heading">
        <span className="eyebrow form-eyebrow">WELCOME BACK · {roleLabels[role].toUpperCase()}</span>
        <h2>Sign in to your account</h2>
        <p>Pick up right where your career journey left off.</p>
      </div>
      <AlertMessage>{error}</AlertMessage>
      {toast && (
        <div className={`toast toast-${toastType}`} role={toastType === 'notice' ? 'status' : 'alert'}>
          {toast}
        </div>
      )}
      <AuthRoleLinks currentRole={role} />
      <form onSubmit={handleSubmit}>
        <label htmlFor="login-email">Email address</label>
        <input
          id="login-email"
          type="email"
          autoComplete="email"
          placeholder="you@example.com"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          required
        />
        <label htmlFor="login-password">Password</label>
        <input
          id="login-password"
          type="password"
          autoComplete="current-password"
          placeholder="Enter your password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          required
        />
        {role !== 'admin' && (
          <Link className="forgot-link" to={`/auth/forgot-password/${role}`}>Forgot password?</Link>
        )}
        <Button type="submit" disabled={busy} aria-busy={busy}>
          {busy && <span className="button-spinner" aria-hidden="true" />}
          {busy ? 'Signing in…' : 'Sign in'} <span aria-hidden="true">→</span>
        </Button>
      </form>
      {role !== 'admin' && (
        <>
          <div className="divider"><span>NEW TO CAMPUSCONNECT?</span></div>
          <Link className="secondary-button" to={`/auth/register/${role}`}>Create a {roleLabels[role].toLowerCase()} account</Link>
        </>
      )}
      {role === 'admin' && <p className="admin-note">Administrator accounts are provisioned by your platform administrator.</p>}
    </div>
  )
}
