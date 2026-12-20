import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { CollegeStatusBadge } from '../components/molecules/CollegeStatusBadge'
import { AuthLayout } from '../components/organisms/AuthLayout'
import { CollegeAnalyticsPanel } from '../components/organisms/college/CollegeAnalyticsPanel'
import { CollegeCompaniesPanel } from '../components/organisms/college/CollegeCompaniesPanel'
import { CollegeDepartmentsPanel } from '../components/organisms/college/CollegeDepartmentsPanel'
import { CollegeStudentsPanel } from '../components/organisms/college/CollegeStudentsPanel'
import { apiErrorMessage } from '../services/apiClient'
import {
  createDepartment,
  decideCompany,
  decideStudent,
  deleteDepartment,
  getCollegeAnalytics,
  getCollegeProfile,
  getCollegeStudents,
  getCompanyRequests,
  getDepartments,
} from '../services/collegeService'
import '../styles/college.css'

const initialFilters = { dept_id: '', placement_status: '' }

export function CollegeDashboardPage() {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const [profile, setProfile] = useState(null)
  const [analytics, setAnalytics] = useState(null)
  const [departments, setDepartments] = useState([])
  const [companies, setCompanies] = useState([])
  const [students, setStudents] = useState([])
  const [filters, setFilters] = useState(initialFilters)
  const [departmentName, setDepartmentName] = useState('')
  const [profileLoading, setProfileLoading] = useState(true)
  const [dashboardLoading, setDashboardLoading] = useState(true)
  const [studentsLoading, setStudentsLoading] = useState(true)
  const [actionId, setActionId] = useState(null)
  const [submittingDepartment, setSubmittingDepartment] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const fetchOverview = useCallback(() => Promise.all([
    getCollegeAnalytics(),
    getDepartments(),
    getCompanyRequests(),
  ]), [])

  const refreshDashboard = useCallback(async () => {
    const [nextAnalytics, nextDepartments, nextCompanies] = await fetchOverview()
    setAnalytics(nextAnalytics)
    setDepartments(nextDepartments)
    setCompanies(nextCompanies)
  }, [fetchOverview])

  useEffect(() => {
    let active = true
    getCollegeProfile()
      .then((result) => {
        if (active) setProfile(result)
      })
      .catch((requestError) => {
        if (active) setError(apiErrorMessage(requestError))
      })
      .finally(() => {
        if (active) setProfileLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    if (profile?.approval_status !== 'Approved') return undefined
    let active = true
    fetchOverview()
      .then(([nextAnalytics, nextDepartments, nextCompanies]) => {
        if (active) {
          setAnalytics(nextAnalytics)
          setDepartments(nextDepartments)
          setCompanies(nextCompanies)
        }
      })
      .catch((requestError) => {
        if (active) setError(apiErrorMessage(requestError))
      })
      .finally(() => {
        if (active) setDashboardLoading(false)
      })
    return () => {
      active = false
    }
  }, [fetchOverview, profile?.approval_status])

  useEffect(() => {
    if (profile?.approval_status !== 'Approved') return undefined
    let active = true
    getCollegeStudents(filters)
      .then((result) => {
        if (active) setStudents(result)
      })
      .catch((requestError) => {
        if (active) setError(apiErrorMessage(requestError))
      })
      .finally(() => {
        if (active) setStudentsLoading(false)
      })
    return () => {
      active = false
    }
  }, [filters, profile?.approval_status])

  async function handleCreateDepartment(event) {
    event.preventDefault()
    setSubmittingDepartment(true)
    setError('')
    setNotice('')
    try {
      await createDepartment({ department_name: departmentName.trim() })
      setDepartmentName('')
      setNotice('Department added.')
      await refreshDashboard()
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setSubmittingDepartment(false)
    }
  }

  async function handleDeleteDepartment(department) {
    if (!window.confirm(`Delete ${department.department_name}?`)) return
    setActionId(`department-${department.dept_id}`)
    setError('')
    setNotice('')
    try {
      await deleteDepartment(department.dept_id)
      setNotice(`${department.department_name} deleted.`)
      if (filters.dept_id === String(department.dept_id)) {
        setFilters((current) => ({ ...current, dept_id: '' }))
      }
      await refreshDashboard()
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setActionId(null)
    }
  }

  async function handleCompanyDecision(company, status) {
    setActionId(`company-${company.company_id}`)
    setError('')
    setNotice('')
    try {
      await decideCompany({ company_id: company.company_id, status })
      setNotice(`${company.company_name} ${status.toLowerCase()}.`)
      setCompanies(await getCompanyRequests())
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setActionId(null)
    }
  }

  async function handleStudentDecision(student, status) {
    setActionId(`student-${student.student_id}`)
    setError('')
    setNotice('')
    try {
      await decideStudent({ student_id: student.student_id, status })
      setNotice(`${student.student_name} ${status.toLowerCase()}.`)
      setStudents(await getCollegeStudents(filters))
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setActionId(null)
    }
  }

  async function handleLogout() {
    try {
      await logout()
      navigate('/auth/login/college', { replace: true })
    } catch (requestError) {
      navigate('/auth/login/college', {
        replace: true,
        state: { notice: `Signed out locally, but the server could not revoke the session: ${apiErrorMessage(requestError)}` },
      })
    }
  }

  function updateFilter(event) {
    const { name, value } = event.target
    setStudentsLoading(true)
    setFilters((current) => ({ ...current, [name]: value }))
  }

  return (
    <AuthLayout wide>
      <div className="form-content college-dashboard">
        <header className="college-header">
          <div>
            <span className="eyebrow form-eyebrow">COLLEGE PORTAL</span>
            <h1>{profileLoading ? 'Loading college…' : (profile?.college_name || 'College dashboard')}</h1>
            {profile?.email && <p>{profile.email}</p>}
            {profile?.college_id && (
              <p className="college-identifier">College ID: <code>{profile.college_id}</code></p>
            )}
          </div>
          <div className="college-header-actions">
            {profile?.approval_status && <CollegeStatusBadge status={profile.approval_status} />}
            <button className="college-signout" type="button" onClick={handleLogout}>Sign out</button>
          </div>
        </header>

        {error && <div className="college-alert college-alert-error" role="alert">{error}</div>}
        {notice && <div className="college-alert college-alert-success" role="status">{notice}</div>}

        {!profileLoading && profile?.approval_status !== 'Approved' && (
          <section className="college-review-notice">
            <span className="college-review-icon" aria-hidden="true">!</span>
            <div>
              <h2>Account {profile?.approval_status?.toLowerCase() || 'unavailable'}</h2>
              <p>
                {profile?.approval_status === 'Pending'
                  ? 'Your account is waiting for admin approval. Department and placement management will be available once approved.'
                  : 'Your account is not approved for college management. Contact the portal administrator for assistance.'}
              </p>
            </div>
          </section>
        )}

        {profile?.approval_status === 'Approved' && (
          <>
            <CollegeAnalyticsPanel analytics={analytics} loading={dashboardLoading} />
            <CollegeDepartmentsPanel
              departments={departments}
              loading={dashboardLoading}
              name={departmentName}
              onNameChange={setDepartmentName}
              onCreate={handleCreateDepartment}
              creating={submittingDepartment}
              actionId={actionId}
              onDelete={handleDeleteDepartment}
            />
            <CollegeCompaniesPanel
              companies={companies}
              loading={dashboardLoading}
              actionId={actionId}
              onDecision={handleCompanyDecision}
            />
            <CollegeStudentsPanel
              students={students}
              departments={departments}
              filters={filters}
              onFilterChange={updateFilter}
              loading={studentsLoading}
              actionId={actionId}
              onDecision={handleStudentDecision}
            />
          </>
        )}
      </div>
    </AuthLayout>
  )
}
