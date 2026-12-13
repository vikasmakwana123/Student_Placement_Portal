import { useState } from 'react'

const applicationStatuses = ['Applied', 'Shortlisted', 'Interviewing', 'Offered', 'Rejected']

function CompanyApplicantCard({
  applicant,
  saving,
  onStatusUpdate,
  onSchedule,
  onInterviewUpdate,
  onDownloadResume,
}) {
  const [status, setStatus] = useState(applicant.application_status)
  const [roundName, setRoundName] = useState('')
  const [scheduledAt, setScheduledAt] = useState('')
  const [meetingLink, setMeetingLink] = useState('')
  const [feedback, setFeedback] = useState('')
  const [interviewStatuses, setInterviewStatuses] = useState({})
  const [busyInterviewId, setBusyInterviewId] = useState(null)

  async function submitSchedule(event) {
    event.preventDefault()
    const success = await onSchedule({
      app_id: applicant.app_id,
      round_name: roundName.trim(),
      scheduled_at: new Date(scheduledAt).toISOString(),
      meeting_link: meetingLink.trim() || null,
    })
    if (success) {
      setRoundName('')
      setScheduledAt('')
      setMeetingLink('')
    }
  }

  async function updateInterview(interview) {
    setBusyInterviewId(interview.interview_id)
    await onInterviewUpdate({
      interview_id: interview.interview_id,
      status: interviewStatuses[interview.interview_id] || interview.status,
      feedback: feedback.trim() || interview.feedback || '',
    })
    setBusyInterviewId(null)
    setFeedback('')
  }

  return (
    <article className="company-applicant-card">
      <div className="company-applicant-heading">
        <div>
          <h3>{applicant.student_name}</h3>
          <p>{applicant.email} · {applicant.department_name || 'Department not listed'}</p>
          {applicant.phone_no && <p>{applicant.phone_no}</p>}
        </div>
        <strong>CGPA {applicant.cgpa ?? '—'}</strong>
      </div>
      <div className="company-applicant-skills">
        {applicant.skills.map((skill) => (
          <span key={skill.skill_id}>{skill.skill_name} · {skill.proficiency_level}</span>
        ))}
        {applicant.skills.length === 0 && <span>No skills listed</span>}
      </div>
      <div className="company-applicant-actions">
        {applicant.submitted_resume_url && (
          <button type="button" className="company-secondary-button" onClick={() => onDownloadResume(applicant)}>
            Download submitted resume
          </button>
        )}
        <label>
          Application status
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            {applicationStatuses.map((value) => <option value={value} key={value}>{value}</option>)}
          </select>
        </label>
        <button
          type="button"
          className="company-primary-button"
          disabled={saving}
          onClick={() => onStatusUpdate(applicant.app_id, status)}
        >Update status</button>
      </div>
      <form className="company-interview-form" onSubmit={submitSchedule}>
        <h4>Schedule an interview</h4>
        <label>
          Round
          <input value={roundName} onChange={(event) => setRoundName(event.target.value)} required maxLength="100" />
        </label>
        <label>
          Date and time
          <input type="datetime-local" value={scheduledAt} onChange={(event) => setScheduledAt(event.target.value)} required />
        </label>
        <label>
          Meeting link
          <input type="url" value={meetingLink} onChange={(event) => setMeetingLink(event.target.value)} />
        </label>
        <button type="submit" className="company-secondary-button" disabled={saving}>Schedule interview</button>
      </form>
      {applicant.interviews.length > 0 && (
        <div className="company-interviews">
          <h4>Interview rounds</h4>
          {applicant.interviews.map((interview) => (
            <div className="company-interview-row" key={interview.interview_id}>
              <div>
                <strong>{interview.round_name}</strong>
                <span>{new Date(interview.scheduled_at).toLocaleString()}</span>
                {interview.meeting_link && <a href={interview.meeting_link} target="_blank" rel="noreferrer">Meeting link</a>}
                {interview.feedback && <p>{interview.feedback}</p>}
              </div>
              <div className="company-interview-update">
                <select
                  aria-label={`Status for ${interview.round_name}`}
                  value={interviewStatuses[interview.interview_id] || interview.status}
                  onChange={(event) => setInterviewStatuses((current) => ({
                    ...current,
                    [interview.interview_id]: event.target.value,
                  }))}
                >
                  <option value="Scheduled">Scheduled</option>
                  <option value="Completed">Completed</option>
                  <option value="Cancelled">Cancelled</option>
                </select>
                <input
                  aria-label={`Feedback for ${interview.round_name}`}
                  value={feedback}
                  onChange={(event) => setFeedback(event.target.value)}
                  placeholder="Feedback (optional)"
                  maxLength="5000"
                />
                <button
                  type="button"
                  className="company-secondary-button"
                  disabled={busyInterviewId === interview.interview_id}
                  onClick={() => updateInterview(interview)}
                >{busyInterviewId === interview.interview_id ? 'Saving…' : 'Save interview'}</button>
              </div>
            </div>
          ))}
        </div>
      )}
    </article>
  )
}

export function CompanyApplicantsPanel({
  job,
  applicants,
  loading,
  savingApplicationId,
  onStatusUpdate,
  onSchedule,
  onInterviewUpdate,
  onDownloadResume,
}) {
  if (!job) return null

  return (
    <section className="company-section">
      <div className="company-section-heading">
        <div>
          <h2>Applicants · {job.job_title}</h2>
          <p>Review student profiles and manage their application and interview progress.</p>
        </div>
      </div>
      <div className="company-applicant-list">
        {applicants.map((applicant) => (
          <CompanyApplicantCard
            key={applicant.app_id}
            applicant={applicant}
            saving={savingApplicationId === applicant.app_id}
            onStatusUpdate={onStatusUpdate}
            onSchedule={onSchedule}
            onInterviewUpdate={onInterviewUpdate}
            onDownloadResume={onDownloadResume}
          />
        ))}
        {!loading && applicants.length === 0 && <p className="company-empty">No applications for this job yet.</p>}
        {loading && <p className="company-empty">Loading applicants…</p>}
      </div>
    </section>
  )
}
