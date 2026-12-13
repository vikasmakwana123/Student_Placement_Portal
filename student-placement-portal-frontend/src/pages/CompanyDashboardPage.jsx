import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { AuthLayout } from '../components/organisms/AuthLayout'
import { CompanyApplicantsPanel } from '../components/organisms/company/CompanyApplicantsPanel'
import { CompanyCollegeRequestsPanel } from '../components/organisms/company/CompanyCollegeRequestsPanel'
import { CompanyJobsPanel } from '../components/organisms/company/CompanyJobsPanel'
import { CompanyProfilePanel } from '../components/organisms/company/CompanyProfilePanel'
import { apiErrorMessage } from '../services/apiClient'
import {
  closeCompanyJob,
  createCompanyJob,
  downloadApplicantResume,
  getCompanyApplicants,
  getCompanyCollegeRequests,
  getCompanyJobs,
  getCompanyProfile,
  requestCollegeAccess,
  scheduleCompanyInterview,
  updateApplicationStatus,
  updateCompanyInterview,
  updateCompanyJob,
  updateCompanyProfile,
} from '../services/companyService'
import '../styles/company.css'

function profileToForm(profile) {
  return {
    company_name: profile.company_name || '',
    website: profile.website || '',
    contact_person: profile.contact_person || '',
    contact_phone: profile.contact_phone || '',
    company_description: profile.company_description || '',
  }
}

export function CompanyDashboardPage() {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const [profile, setProfile] = useState(null)
  const [profileForm, setProfileForm] = useState(null)
  const [jobs, setJobs] = useState([])
  const [collegeRequests, setCollegeRequests] = useState([])
  const [selectedJob, setSelectedJob] = useState(null)
  const [applicants, setApplicants] = useState([])
  const [loading, setLoading] = useState(true)
  const [applicantsLoading, setApplicantsLoading] = useState(false)
  const [savingProfile, setSavingProfile] = useState(false)
  const [savingJob, setSavingJob] = useState(false)
  const [submittingCollegeRequest, setSubmittingCollegeRequest] = useState(false)
  const [closingJobId, setClosingJobId] = useState(null)
  const [savingApplicationId, setSavingApplicationId] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([getCompanyProfile(), getCompanyJobs(), getCompanyCollegeRequests()])
      .then(([nextProfile, nextJobs, nextRequests]) => {
        if (active) {
          setProfile(nextProfile)
          setProfileForm(profileToForm(nextProfile))
          setJobs(nextJobs)
          setCollegeRequests(nextRequests)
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
  }, [])

  function updateProfileForm(event) {
    const { name, value } = event.target
    setProfileForm((current) => ({ ...current, [name]: value }))
  }

  async function handleSaveProfile(event) {
    event.preventDefault()
    setSavingProfile(true)
    setError('')
    setNotice('')
    try {
      const updated = await updateCompanyProfile(profileForm)
      setProfile(updated)
      setProfileForm(profileToForm(updated))
      setNotice('Company profile updated.')
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setSavingProfile(false)
    }
  }

  async function handleCollegeRequest(collegeId) {
    setSubmittingCollegeRequest(true)
    setError('')
    setNotice('')
    try {
      const result = await requestCollegeAccess(collegeId)
      setCollegeRequests(await getCompanyCollegeRequests())
      setNotice(`Access request sent to ${result.college_name}.`)
      return true
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
      return false
    } finally {
      setSubmittingCollegeRequest(false)
    }
  }

  async function handleSaveJob(details) {
    setSavingJob(true)
    setError('')
    setNotice('')
    try {
      const saved = details.job_id
        ? await updateCompanyJob(details)
        : await createCompanyJob(details)
      setJobs(await getCompanyJobs())
      setNotice(details.job_id ? 'Job posting updated.' : 'Job posting published.')
      if (selectedJob?.job_id === saved.job_id) setSelectedJob(saved)
      return true
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
      return false
    } finally {
      setSavingJob(false)
    }
  }

  async function handleCloseJob(job) {
    if (!window.confirm(`Close "${job.job_title}"? Existing applications will be kept.`)) return
    setClosingJobId(job.job_id)
    setError('')
    setNotice('')
    try {
      await closeCompanyJob(job.job_id)
      const updatedJobs = await getCompanyJobs()
      setJobs(updatedJobs)
      setSelectedJob(updatedJobs.find((item) => item.job_id === job.job_id) || null)
      setNotice(`"${job.job_title}" is now closed.`)
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setClosingJobId(null)
    }
  }

  async function loadApplicants(job) {
    setSelectedJob(job)
    setApplicantsLoading(true)
    setError('')
    try {
      setApplicants(await getCompanyApplicants(job.job_id))
    } catch (requestError) {
      setApplicants([])
      setError(apiErrorMessage(requestError))
    } finally {
      setApplicantsLoading(false)
    }
  }

  async function refreshApplicants() {
    if (selectedJob) setApplicants(await getCompanyApplicants(selectedJob.job_id))
  }

  async function handleStatusUpdate(applicationId, applicationStatus) {
    setSavingApplicationId(applicationId)
    setError('')
    setNotice('')
    try {
      await updateApplicationStatus({
        app_id: applicationId,
        application_status: applicationStatus,
      })
      await refreshApplicants()
      setNotice(`Application status changed to ${applicationStatus}.`)
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setSavingApplicationId(null)
    }
  }

  async function handleScheduleInterview(details) {
    setError('')
    setNotice('')
    try {
      await scheduleCompanyInterview(details)
      await refreshApplicants()
      setNotice('Interview scheduled.')
      return true
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
      return false
    }
  }

  async function handleInterviewUpdate(details) {
    setError('')
    setNotice('')
    try {
      await updateCompanyInterview(details)
      await refreshApplicants()
      setNotice('Interview updated.')
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    }
  }

  async function handleDownloadResume(applicant) {
    setError('')
    try {
      const blob = await downloadApplicantResume(applicant.app_id)
      const url = URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = `applicant-${applicant.student_id}-resume.pdf`
      document.body.appendChild(anchor)
      anchor.click()
      anchor.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    }
  }

  async function handleLogout() {
    try {
      await logout()
      navigate('/auth/login/company', { replace: true })
    } catch (requestError) {
      navigate('/auth/login/company', {
        replace: true,
        state: { notice: `Signed out locally, but the server could not revoke the session: ${apiErrorMessage(requestError)}` },
      })
    }
  }

  return (
    <AuthLayout wide>
      <div className="form-content company-dashboard">
        <header className="company-header">
          <div>
            <span className="eyebrow form-eyebrow">COMPANY PORTAL</span>
            <h1>{loading ? 'Loading company…' : (profile?.company_name || 'Company dashboard')}</h1>
            {profile?.email && <p>{profile.email}</p>}
            {profile?.company_id && <p className="company-identifier">Company ID: <code>{profile.company_id}</code></p>}
          </div>
          <button type="button" className="company-secondary-button" onClick={handleLogout}>Sign out</button>
        </header>

        {error && <div className="company-alert company-alert-error" role="alert">{error}</div>}
        {notice && <div className="company-alert company-alert-success" role="status">{notice}</div>}

        {profileForm && (
          <>
            <CompanyProfilePanel
              values={profileForm}
              onChange={updateProfileForm}
              onSubmit={handleSaveProfile}
              saving={savingProfile}
            />
            <CompanyCollegeRequestsPanel
              requests={collegeRequests}
              onRequest={handleCollegeRequest}
              submitting={submittingCollegeRequest}
            />
            <CompanyJobsPanel
              jobs={jobs}
              saving={savingJob}
              closingJobId={closingJobId}
              selectedJobId={selectedJob?.job_id}
              onSave={handleSaveJob}
              onClose={handleCloseJob}
              onApplicants={loadApplicants}
            />
            <CompanyApplicantsPanel
              job={selectedJob}
              applicants={applicants}
              loading={applicantsLoading}
              savingApplicationId={savingApplicationId}
              onStatusUpdate={handleStatusUpdate}
              onSchedule={handleScheduleInterview}
              onInterviewUpdate={handleInterviewUpdate}
              onDownloadResume={handleDownloadResume}
            />
          </>
        )}
      </div>
    </AuthLayout>
  )
}
