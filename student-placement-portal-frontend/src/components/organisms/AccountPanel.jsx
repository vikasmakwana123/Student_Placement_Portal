import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'
import { Button } from '../atoms/Button'
import { AlertMessage } from '../molecules/AlertMessage'

export function AccountPanel({ user }) {
  const { logout, changePassword } = useAuth()
  const navigate = useNavigate()
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function handlePasswordChange(event) {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const result = await changePassword({
        current_password: currentPassword,
        new_password: newPassword,
      })
      navigate(`/auth/login/${user.role.toLowerCase()}`, {
        replace: true,
        state: { notice: result.message },
      })
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  async function handleLogout() {
    try {
      await logout()
    } catch (requestError) {
      navigate(`/auth/login/${user.role.toLowerCase()}`, {
        replace: true,
        state: { notice: `Signed out locally, but the server could not revoke the session: ${requestError.message}` },
      })
    }
  }

  return (
    <div className="form-content dashboard-content">
      <span className="eyebrow form-eyebrow">YOU’RE SIGNED IN</span>
      <h2>Welcome to your next step.</h2>
      <p className="dashboard-copy">Your authentication is ready. Your role-specific placement tools can be added here next.</p>
      <div className="account-card">
        <span className="account-icon">{user.role?.slice(0, 1) || 'U'}</span>
        <div><strong>{user.role || 'Portal member'}</strong><span>Account ID {user.user_id || 'restored'}</span></div>
        <span className="status-pill">ACTIVE</span>
      </div>
      <AlertMessage>{error}</AlertMessage>
      <form onSubmit={handlePasswordChange} className="password-form">
        <h3>Change password</h3>
        <label htmlFor="current-password">Current password</label>
        <input id="current-password" type="password" autoComplete="current-password" value={currentPassword} onChange={(event) => setCurrentPassword(event.target.value)} required />
        <label htmlFor="new-password">New password</label>
        <input id="new-password" type="password" autoComplete="new-password" value={newPassword} onChange={(event) => setNewPassword(event.target.value)} minLength="12" maxLength="72" pattern="(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).+" required />
        <Button type="submit" disabled={busy}>{busy ? 'Updating…' : 'Update password'}</Button>
      </form>
      <button className="text-button signout-button" type="button" onClick={handleLogout}>Sign out <span aria-hidden="true">↗</span></button>
    </div>
  )
}
