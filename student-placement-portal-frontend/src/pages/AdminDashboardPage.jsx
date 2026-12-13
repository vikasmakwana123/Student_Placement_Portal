import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { AuthLayout } from '../components/organisms/AuthLayout'
import { apiErrorMessage } from '../services/apiClient'
import {
  createCollege,
  decideCollege,
  deleteCollege,
  getAdminAnalytics,
  getColleges,
} from '../services/adminService'
import '../styles/admin.css'

const initialForm = {
  email: '',
  password: '',
  college_name: '',
  phone_no: '',
  address: '',
  approval_status: 'Approved',
}

const metrics = [
  ['total_colleges', 'Colleges'],
  ['total_companies', 'Companies'],
  ['total_students', 'Students'],
  ['total_active_jobs', 'Active jobs'],
]

export function AdminDashboardPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [analytics, setAnalytics] = useState(null)
  const [colleges, setColleges] = useState([])
  const [approvalFilter, setApprovalFilter] = useState('')
  const [form, setForm] = useState(initialForm)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [actionCollegeId, setActionCollegeId] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const refresh = useCallback(async () => {
    const [nextAnalytics, nextColleges] = await Promise.all([
      getAdminAnalytics(),
      getColleges(approvalFilter),
    ])
    setAnalytics(nextAnalytics)
    setColleges(nextColleges)
  }, [approvalFilter])

  useEffect(() => {
    let active = true
    Promise.all([getAdminAnalytics(), getColleges(approvalFilter)])
      .then(([nextAnalytics, nextColleges]) => {
        if (active) {
          setAnalytics(nextAnalytics)
          setColleges(nextColleges)
        }
      })
      .catch((requestError) => {
        if (active) setError(apiErrorMessage(requestError))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [approvalFilter])

  async function handleCreateCollege(event) {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    setNotice('')
    try {
      await createCollege(form)
      setForm(initialForm)
      setNotice('College account created.')
      await refresh()
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setSubmitting(false)
    }
  }

  async function handleDecision(college, approvalStatus) {
    setActionCollegeId(college.college_id)
    setError('')
    setNotice('')
    try {
      await decideCollege({
        college_id: college.college_id,
        approval_status: approvalStatus,
      })
      setNotice(`${college.college_name} marked ${approvalStatus.toLowerCase()}.`)
      await refresh()
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setActionCollegeId(null)
    }
  }

  async function handleDelete(college) {
    if (!window.confirm(`Delete ${college.college_name}? This cannot be undone.`)) return
    setActionCollegeId(college.college_id)
    setError('')
    setNotice('')
    try {
      await deleteCollege(college.college_id)
      setNotice(`${college.college_name} deleted.`)
      await refresh()
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setActionCollegeId(null)
    }
  }

  async function handleLogout() {
    try {
      await logout()
      navigate('/auth/login/admin', { replace: true })
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    }
  }

  function updateForm(event) {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
  }

  return (
    <AuthLayout wide>
      <div className="form-content admin-dashboard">
        <header className="admin-header">
          <div>
            <span className="eyebrow form-eyebrow">ADMINISTRATION</span>
            <h1>Platform overview</h1>
            <p>Manage college access and monitor placement activity.</p>
          </div>
          <button className="admin-signout" type="button" onClick={handleLogout}>Sign out</button>
        </header>

        {error && <div className="admin-alert admin-alert-error" role="alert">{error}</div>}
        {notice && <div className="admin-alert admin-alert-success" role="status">{notice}</div>}

        <section className="admin-metrics" aria-label="Platform analytics">
          {metrics.map(([key, label]) => (
            <article className="admin-metric" key={key}>
              <span>{label}</span>
              <strong>{loading ? '—' : (analytics?.[key] ?? 0).toLocaleString()}</strong>
            </article>
          ))}
          <article className="admin-metric admin-metric-rate">
            <span>Placement rate</span>
            <strong>{loading ? '—' : `${analytics?.overall_placement_rate ?? 0}%`}</strong>
          </article>
        </section>

        <section className="admin-section">
          <div className="admin-section-heading">
            <div>
              <h2>College accounts</h2>
              <p>Review access requests and manage college accounts.</p>
            </div>
            <label className="admin-filter">
              <span>Approval status</span>
              <select
                value={approvalFilter}
                onChange={(event) => {
                  setLoading(true)
                  setError('')
                  setApprovalFilter(event.target.value)
                }}
              >
                <option value="">All statuses</option>
                <option value="Pending">Pending</option>
                <option value="Approved">Approved</option>
                <option value="Rejected">Rejected</option>
              </select>
            </label>
          </div>
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead>
                <tr>
                  <th scope="col">College</th>
                  <th scope="col">Email</th>
                  <th scope="col">Phone</th>
                  <th scope="col">Status</th>
                  <th scope="col"><span className="visually-hidden">Actions</span></th>
                </tr>
              </thead>
              <tbody>
                {colleges.map((college) => (
                  <tr key={college.college_id}>
                    <td data-label="College">{college.college_name}</td>
                    <td data-label="Email">{college.email}</td>
                    <td data-label="Phone">{college.phone_no || '—'}</td>
                    <td data-label="Status">
                      <span className={`approval-badge approval-${college.approval_status.toLowerCase()}`}>
                        {college.approval_status}
                      </span>
                    </td>
                    <td className="admin-actions">
                      {college.approval_status !== 'Approved' && (
                        <button
                          type="button"
                          className="admin-action"
                          disabled={actionCollegeId === college.college_id}
                          onClick={() => handleDecision(college, 'Approved')}
                        >Approve</button>
                      )}
                      {college.approval_status !== 'Rejected' && (
                        <button
                          type="button"
                          className="admin-action"
                          disabled={actionCollegeId === college.college_id}
                          onClick={() => handleDecision(college, 'Rejected')}
                        >Reject</button>
                      )}
                      <button
                        type="button"
                        className="admin-action admin-action-danger"
                        disabled={actionCollegeId === college.college_id}
                        onClick={() => handleDelete(college)}
                      >Delete</button>
                    </td>
                  </tr>
                ))}
                {!loading && colleges.length === 0 && (
                  <tr><td className="admin-empty" colSpan="5">No colleges match this filter.</td></tr>
                )}
              </tbody>
            </table>
            {loading && <p className="admin-loading">Loading colleges…</p>}
          </div>
        </section>

        <section className="admin-section admin-create-section">
          <div className="admin-section-heading">
            <div>
              <h2>Add a college</h2>
              <p>Create a college login directly from the admin dashboard.</p>
            </div>
          </div>
          <form className="admin-create-form" onSubmit={handleCreateCollege}>
            <label>
              College name
              <input name="college_name" value={form.college_name} onChange={updateForm} required maxLength="255" />
            </label>
            <label>
              Email
              <input name="email" type="email" value={form.email} onChange={updateForm} required maxLength="255" />
            </label>
            <label>
              Temporary password
              <input
                name="password"
                type="password"
                value={form.password}
                onChange={updateForm}
                required
                minLength="12"
                maxLength="72"
                pattern="(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).+"
                title="Use 12–72 characters with uppercase, lowercase, a number, and a symbol."
              />
            </label>
            <label>
              Phone
              <input name="phone_no" value={form.phone_no} onChange={updateForm} maxLength="20" />
            </label>
            <label className="admin-address">
              Address
              <input name="address" value={form.address} onChange={updateForm} maxLength="2000" />
            </label>
            <label>
              Initial status
              <select name="approval_status" value={form.approval_status} onChange={updateForm}>
                <option value="Approved">Approved</option>
                <option value="Pending">Pending</option>
                <option value="Rejected">Rejected</option>
              </select>
            </label>
            <button type="submit" className="admin-submit" disabled={submitting}>
              {submitting ? 'Creating…' : 'Create college account'}
            </button>
          </form>
        </section>
        <p className="admin-session">Signed in as {user.email}</p>
      </div>
    </AuthLayout>
  )
}
