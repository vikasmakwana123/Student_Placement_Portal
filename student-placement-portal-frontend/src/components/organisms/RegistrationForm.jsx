import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'
import { Button } from '../atoms/Button'
import { AlertMessage } from '../molecules/AlertMessage'
import { FormField } from '../molecules/FormField'

const roleLabels = {
  student: 'Student',
  college: 'College',
  company: 'Company',
}

export function RegistrationForm({ role }) {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [values, setValues] = useState({})
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  function update(field, value) {
    setValues((current) => ({ ...current, [field]: value }))
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setBusy(true)
    const payload = {
      role: role.toUpperCase(),
      email: values.email?.trim(),
      password: values.password,
    }
    const fields = role === 'student'
      ? ['student_name', 'college_id', 'dept_id', 'phone_no', 'graduation_year', 'cgpa']
      : role === 'college'
        ? ['college_name', 'phone_no', 'address']
        : ['company_name', 'website', 'contact_person', 'contact_phone', 'company_description']
    fields.forEach((field) => {
      if (values[field] !== undefined && values[field] !== '') {
        payload[field] = ['college_id', 'dept_id', 'graduation_year', 'cgpa'].includes(field)
          ? Number(values[field])
          : values[field]
      }
    })

    try {
      await register(payload)
      const notice = role === 'college'
        ? 'Your college registration is awaiting administrator approval. You can sign in once it has been approved.'
        : 'Your account is ready. Sign in to continue.'
      navigate(`/auth/login/${role}`, { state: { notice } })
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="form-content register-content">
      <div className="form-heading">
        <span className="eyebrow form-eyebrow">GET STARTED · {roleLabels[role].toUpperCase()}</span>
        <h2>Create your account</h2>
        <p>Join the community connecting education to opportunity.</p>
      </div>
      <AlertMessage>{error}</AlertMessage>
      <form onSubmit={handleSubmit} className="register-form">
        <div className="field-grid">
          <FormField label="Email address" name="email" type="email" autoComplete="email" value={values.email || ''} onChange={(event) => update('email', event.target.value)} required />
          <FormField label="Password" name="password" type="password" autoComplete="new-password" value={values.password || ''} onChange={(event) => update('password', event.target.value)} minLength="12" maxLength="72" pattern="(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).+" required />
          {role === 'student' && <>
            <FormField label="Full name" name="student_name" value={values.student_name || ''} onChange={(event) => update('student_name', event.target.value)} required />
            <FormField label="Phone number" name="phone_no" type="tel" value={values.phone_no || ''} onChange={(event) => update('phone_no', event.target.value)} />
            <FormField label="College ID" name="college_id" type="number" value={values.college_id || ''} onChange={(event) => update('college_id', event.target.value)} min="1" step="1" required />
            <FormField label="Department ID" name="dept_id" type="number" value={values.dept_id || ''} onChange={(event) => update('dept_id', event.target.value)} min="1" step="1" required />
            <FormField label="Graduation year" name="graduation_year" type="number" value={values.graduation_year || ''} onChange={(event) => update('graduation_year', event.target.value)} min="2000" max="2100" step="1" required />
            <FormField label="CGPA (optional)" name="cgpa" type="number" value={values.cgpa || ''} onChange={(event) => update('cgpa', event.target.value)} min="0" max="10" step="0.01" />
          </>}
          {role === 'college' && <>
            <FormField label="College name" name="college_name" value={values.college_name || ''} onChange={(event) => update('college_name', event.target.value)} required />
            <FormField label="Phone number" name="phone_no" type="tel" value={values.phone_no || ''} onChange={(event) => update('phone_no', event.target.value)} />
            <FormField label="Address" name="address" value={values.address || ''} onChange={(event) => update('address', event.target.value)} />
          </>}
          {role === 'company' && <>
            <FormField label="Company name" name="company_name" value={values.company_name || ''} onChange={(event) => update('company_name', event.target.value)} required />
            <FormField label="Website (optional)" name="website" type="url" value={values.website || ''} onChange={(event) => update('website', event.target.value)} />
            <FormField label="Contact person" name="contact_person" value={values.contact_person || ''} onChange={(event) => update('contact_person', event.target.value)} />
            <FormField label="Contact phone" name="contact_phone" type="tel" value={values.contact_phone || ''} onChange={(event) => update('contact_phone', event.target.value)} />
            <FormField label="Company description" name="company_description" multiline className="full-width" value={values.company_description || ''} onChange={(event) => update('company_description', event.target.value)} rows="2" />
          </>}
        </div>
        <p className="password-hint">Use at least 12 characters with uppercase, lowercase, a number, and a symbol.</p>
        <Button type="submit" disabled={busy}>{busy ? 'Creating account…' : 'Create account'} <span aria-hidden="true">→</span></Button>
      </form>
      <p className="switch-copy">Already registered? <Link to={`/auth/login/${role}`}>Sign in</Link></p>
      {role === 'student' && <p className="admin-note">Ask your college administrator for your college and department IDs.</p>}
    </div>
  )
}
