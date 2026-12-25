import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { apiErrorMessage } from '../../services/apiClient'
import {
  completePasswordReset,
  requestPasswordReset,
  verifyPasswordResetOtp,
} from '../../services/authService'
import { Button } from '../atoms/Button'
import { AlertMessage } from '../molecules/AlertMessage'

const RESEND_SECONDS = 60
const PASSWORD_PATTERN = '(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{12,72}'

const headings = {
  email: ['Reset your password', 'Enter the email for your account and we’ll send a 6-digit code.'],
  otp: ['Enter your code', 'The code expires in 5 minutes. Check your spam folder too.'],
  password: ['Choose a new password', 'Use 12 to 72 characters with upper and lowercase letters, a number and a symbol.'],
}

export function ForgotPasswordForm({ role }) {
  const navigate = useNavigate()
  const [step, setStep] = useState('email')
  const [email, setEmail] = useState('')
  const [otp, setOtp] = useState('')
  // Held in component state only, so it is discarded when the page is left.
  const [resetToken, setResetToken] = useState('')
  const [password, setPassword] = useState('')
  const [confirmation, setConfirmation] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)
  const [cooldown, setCooldown] = useState(0)

  useEffect(() => {
    if (cooldown <= 0) return undefined
    const timeoutId = window.setTimeout(() => setCooldown((value) => value - 1), 1000)
    return () => window.clearTimeout(timeoutId)
  }, [cooldown])

  async function run(action) {
    setError('')
    setNotice('')
    setBusy(true)
    try {
      await action()
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setBusy(false)
    }
  }

  async function sendCode() {
    await requestPasswordReset({ email: email.trim(), role: role.toUpperCase() })
    setOtp('')
    setCooldown(RESEND_SECONDS)
    setStep('otp')
    setNotice('If an eligible account exists, a verification code has been sent.')
  }

  function submit(event) {
    event.preventDefault()
    run(async () => {
      if (step === 'email') {
        await sendCode()
      } else if (step === 'otp') {
        const result = await verifyPasswordResetOtp({
          email: email.trim(), role: role.toUpperCase(), otp,
        })
        setResetToken(result.reset_token)
        setOtp('')
        setStep('password')
      } else {
        if (password !== confirmation) throw new Error('The two passwords do not match.')
        await completePasswordReset({ reset_token: resetToken, new_password: password })
        setResetToken('')
        setPassword('')
        setConfirmation('')
        navigate(`/auth/login/${role}`, {
          replace: true,
          state: { notice: 'Password updated. Sign in with your new password.' },
        })
      }
    })
  }

  function startOver() {
    setStep('email')
    setOtp('')
    setResetToken('')
    setPassword('')
    setConfirmation('')
    setError('')
    setNotice('')
  }

  const [title, description] = headings[step]
  const submitLabel = { email: 'Send code', otp: 'Verify code', password: 'Update password' }[step]

  return (
    <div className="form-content">
      <div className="form-heading">
        <h2>{title}</h2>
        <p>{description}</p>
      </div>
      <AlertMessage>{error}</AlertMessage>
      <AlertMessage type="notice">{notice}</AlertMessage>
      <form onSubmit={submit}>
        {step === 'email' && (
          <>
            <label htmlFor="reset-email">Email address</label>
            <input id="reset-email" type="email" autoComplete="email" maxLength={255} required
              value={email} onChange={(event) => setEmail(event.target.value)} />
          </>
        )}
        {step === 'otp' && (
          <>
            <label htmlFor="reset-otp">6-digit code</label>
            <input id="reset-otp" inputMode="numeric" autoComplete="one-time-code" pattern="\d{6}"
              maxLength={6} required autoFocus value={otp}
              onChange={(event) => setOtp(event.target.value.replace(/\D/g, ''))} />
          </>
        )}
        {step === 'password' && (
          <>
            <label htmlFor="reset-password">New password</label>
            <input id="reset-password" type="password" autoComplete="new-password" required autoFocus
              pattern={PASSWORD_PATTERN} title={headings.password[1]} value={password}
              onChange={(event) => setPassword(event.target.value)} />
            <label htmlFor="reset-confirmation">Confirm new password</label>
            <input id="reset-confirmation" type="password" autoComplete="new-password" required
              value={confirmation} onChange={(event) => setConfirmation(event.target.value)} />
          </>
        )}
        <Button type="submit" disabled={busy} aria-busy={busy}>
          {busy && <span className="button-spinner" aria-hidden="true" />}
          {busy ? 'Please wait…' : submitLabel}
        </Button>
      </form>
      <div className="reset-links">
        {step === 'otp' && (
          <button type="button" disabled={busy || cooldown > 0} onClick={() => run(sendCode)}>
            {cooldown > 0 ? `Resend code in ${cooldown}s` : 'Resend code'}
          </button>
        )}
        {step !== 'email' && <button type="button" onClick={startOver} disabled={busy}>Start again</button>}
        <Link to={`/auth/login/${role}`}>Back to sign in</Link>
      </div>
    </div>
  )
}
