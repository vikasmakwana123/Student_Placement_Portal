import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { AuthLayout } from '../components/organisms/AuthLayout'
import { StudentApplicationsPanel } from '../components/organisms/student/StudentApplicationsPanel'
import { StudentJobsPanel } from '../components/organisms/student/StudentJobsPanel'
import { StudentProfilePanel } from '../components/organisms/student/StudentProfilePanel'
import { StudentResumePanel } from '../components/organisms/student/StudentResumePanel'
import { StudentSkillsPanel } from '../components/organisms/student/StudentSkillsPanel'
import { apiErrorMessage } from '../services/apiClient'
import {
  applyToStudentJob,
  deleteStudentSkill,
  downloadStudentResume,
  getStudentApplications,
  getStudentJobs,
  getStudentProfile,
  getStudentSkillGap,
  saveStudentSkill,
  updateStudentProfile,
  uploadStudentResume,
} from '../services/studentService'
import '../styles/student.css'

const emptyProfileForm = {
  student_name: '',
  phone_no: '',
  address: '',
  graduation_year: '',
  cgpa: '',
  linkedin_url: '',
  github_url: '',
}

function profileToForm(profile) {
  return {
    student_name: profile.student_name || '',
    phone_no: profile.phone_no || '',
    address: profile.address || '',
    graduation_year: profile.graduation_year || '',
    cgpa: profile.cgpa ?? '',
    linkedin_url: profile.linkedin_url || '',
    github_url: profile.github_url || '',
  }
}

export function StudentDashboardPage() {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const [profile, setProfile] = useState(null)
  const [profileForm, setProfileForm] = useState(emptyProfileForm)
  const [jobs, setJobs] = useState([])
  const [applications, setApplications] = useState([])
  const [skillGap, setSkillGap] = useState(null)
  const [loading, setLoading] = useState(true)
  const [jobsLoading, setJobsLoading] = useState(true)
  const [savingProfile, setSavingProfile] = useState(false)
  const [uploadingResume, setUploadingResume] = useState(false)
  const [viewingResume, setViewingResume] = useState(false)
  const [resumePreviewUrl, setResumePreviewUrl] = useState('')
  const [savingSkill, setSavingSkill] = useState(false)
  const [actionSkillId, setActionSkillId] = useState(null)
  const [applyingJobId, setApplyingJobId] = useState(null)
  const [skillGapJobId, setSkillGapJobId] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    if (!resumePreviewUrl) return undefined
    return () => URL.revokeObjectURL(resumePreviewUrl)
  }, [resumePreviewUrl])

  useEffect(() => {
    let active = true
    Promise.all([getStudentProfile(), getStudentApplications(), getStudentJobs()])
      .then(([nextProfile, nextApplications, nextJobs]) => {
        if (active) {
          setProfile(nextProfile)
          setProfileForm(profileToForm(nextProfile))
          setApplications(nextApplications)
          setJobs(nextJobs)
        }
      })
      .catch((requestError) => {
        if (active) setError(apiErrorMessage(requestError))
      })
      .finally(() => {
        if (active) {
          setLoading(false)
          setJobsLoading(false)
        }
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
      const updatedProfile = await updateStudentProfile({
        ...profileForm,
        graduation_year: profileForm.graduation_year
          ? Number(profileForm.graduation_year)
          : null,
        cgpa: profileForm.cgpa === '' ? null : Number(profileForm.cgpa),
      })
      setProfile(updatedProfile)
      setProfileForm(profileToForm(updatedProfile))
      setNotice('Profile updated.')
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setSavingProfile(false)
    }
  }

  async function handleUploadResume(file) {
    if (!file) return false
    if (file.size > 2 * 1024 * 1024) {
      setError('Resume files must not exceed 2 MB.')
      return false
    }
    setUploadingResume(true)
    setError('')
    setNotice('')
    try {
      const result = await uploadStudentResume(file)
      setProfile((current) => ({ ...current, resume_url: result.resume_url }))
      setNotice('Resume uploaded.')
      return true
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
      return false
    } finally {
      setUploadingResume(false)
    }
  }

  async function handleDownloadResume() {
    setError('')
    try {
      const blob = await downloadStudentResume(profile.resume_url)
      const url = URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = 'resume.pdf'
      document.body.appendChild(anchor)
      anchor.click()
      anchor.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    }
  }

  async function handleViewResume() {
    setViewingResume(true)
    setError('')
    try {
      const blob = await downloadStudentResume(profile.resume_url)
      setResumePreviewUrl(URL.createObjectURL(new Blob([blob], { type: 'application/pdf' })))
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setViewingResume(false)
    }
  }

  async function handleSaveSkill(details) {
    setSavingSkill(true)
    setError('')
    setNotice('')
    try {
      const savedSkill = await saveStudentSkill(details)
      setProfile((current) => ({
        ...current,
        skills: [
          ...current.skills.filter(
            (skill) => skill.skill_id !== savedSkill.skill_id
              && skill.skill_name.toLowerCase() !== savedSkill.skill_name.toLowerCase(),
          ),
          savedSkill,
        ].sort((first, second) => first.skill_name.localeCompare(second.skill_name)),
      }))
      setNotice(`${savedSkill.skill_name} saved.`)
      return true
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
      return false
    } finally {
      setSavingSkill(false)
    }
  }

  async function handleDeleteSkill(skill) {
    setActionSkillId(skill.skill_id)
    setError('')
    setNotice('')
    try {
      await deleteStudentSkill(skill.skill_id)
      setProfile((current) => ({
        ...current,
        skills: current.skills.filter((item) => item.skill_id !== skill.skill_id),
      }))
      setNotice(`${skill.skill_name} removed.`)
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setActionSkillId(null)
    }
  }

  async function handleJobSearch(filters) {
    setJobsLoading(true)
    setError('')
    try {
      setJobs(await getStudentJobs(filters))
      setSkillGap(null)
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setJobsLoading(false)
    }
  }

  async function handleApply(job) {
    setApplyingJobId(job.job_id)
    setError('')
    setNotice('')
    try {
      await applyToStudentJob(job.job_id)
      setApplications(await getStudentApplications())
      setNotice(`Application submitted for ${job.job_title}.`)
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setApplyingJobId(null)
    }
  }

  async function handleAnalyze(job) {
    setSkillGapJobId(job.job_id)
    setSkillGap(null)
    setError('')
    try {
      setSkillGap(await getStudentSkillGap(job.job_id))
    } catch (requestError) {
      setError(apiErrorMessage(requestError))
    } finally {
      setSkillGapJobId(null)
    }
  }

  async function handleLogout() {
    try {
      await logout()
      navigate('/auth/login/student', { replace: true })
    } catch (requestError) {
      navigate('/auth/login/student', {
        replace: true,
        state: { notice: `Signed out locally, but the server could not revoke the session: ${apiErrorMessage(requestError)}` },
      })
    }
  }

  return (
    <AuthLayout wide>
      <div className="form-content student-dashboard">
        <header className="student-header">
          <div>
            <span className="eyebrow form-eyebrow">STUDENT PORTAL</span>
            <h1>{loading ? 'Loading your dashboard…' : (profile?.student_name || 'Student dashboard')}</h1>
            {profile && (
              <p>{profile.email} · {profile.college_name} · {profile.department_name}</p>
            )}
          </div>
          <button type="button" className="student-secondary-button" onClick={handleLogout}>Sign out</button>
        </header>

        {error && <div className="student-alert student-alert-error" role="alert">{error}</div>}
        {notice && <div className="student-alert student-alert-success" role="status">{notice}</div>}

        {profile && (
          <>
            <section className="student-summary" aria-label="Student summary">
              <article><span>CGPA</span><strong>{profile.cgpa ?? '—'}</strong></article>
              <article><span>Graduation year</span><strong>{profile.graduation_year}</strong></article>
              <article>
                <span>Placement status</span>
                <strong className={`student-status student-status-${profile.placement_status.toLowerCase()}`}>
                  {profile.placement_status}
                </strong>
              </article>
              <article><span>College ID</span><strong>{profile.college_id}</strong></article>
              <article><span>Department ID</span><strong>{profile.dept_id}</strong></article>
            </section>

            <StudentProfilePanel
              values={profileForm}
              onChange={updateProfileForm}
              onSubmit={handleSaveProfile}
              busy={savingProfile}
            />
            <StudentResumePanel
              resumeUrl={profile.resume_url}
              uploading={uploadingResume}
              viewing={viewingResume}
              previewUrl={resumePreviewUrl}
              onUpload={handleUploadResume}
              onView={handleViewResume}
              onClosePreview={() => setResumePreviewUrl('')}
              onDownload={handleDownloadResume}
            />
            <StudentSkillsPanel
              skills={profile.skills}
              saving={savingSkill}
              actionSkillId={actionSkillId}
              onSave={handleSaveSkill}
              onDelete={handleDeleteSkill}
            />
            <StudentJobsPanel
              jobs={jobs}
              loading={jobsLoading}
              applyingJobId={applyingJobId}
              skillGapJobId={skillGapJobId}
              skillGap={skillGap}
              onSearch={handleJobSearch}
              onApply={handleApply}
              onAnalyze={handleAnalyze}
            />
            <StudentApplicationsPanel applications={applications} />
          </>
        )}
      </div>
    </AuthLayout>
  )
}
