const currency = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 0,
})

export function StudentApplicationsPanel({ applications }) {
  return (
    <section className="student-section">
      <div className="student-section-heading">
        <div>
          <h2>My applications</h2>
          <p>Track progress and scheduled interview details.</p>
        </div>
      </div>
      <div className="student-application-list">
        {applications.map((application) => (
          <article className="student-application-card" key={application.app_id}>
            <div className="student-job-heading">
              <div>
                <h3>{application.job_title}</h3>
                <p>{application.company_name} · Applied {new Date(application.applied_at).toLocaleDateString()}</p>
              </div>
              <span className={`student-status student-status-${application.application_status.toLowerCase()}`}>
                {application.application_status}
              </span>
            </div>
            <p className="student-application-salary">
              {application.salary == null ? 'Salary not listed' : currency.format(application.salary)}
            </p>
            {application.interviews.length > 0 && (
              <div className="student-interviews">
                <strong>Interviews</strong>
                {application.interviews.map((interview) => (
                  <div className="student-interview" key={interview.interview_id}>
                    <span>{interview.round_name} · {new Date(interview.scheduled_at).toLocaleString()}</span>
                    <span>{interview.status}{interview.feedback ? ` · ${interview.feedback}` : ''}</span>
                    {interview.meeting_link && (
                      <a href={interview.meeting_link} target="_blank" rel="noreferrer">Open meeting link</a>
                    )}
                  </div>
                ))}
              </div>
            )}
          </article>
        ))}
        {applications.length === 0 && <p className="student-empty">You have not applied to any jobs yet.</p>}
      </div>
    </section>
  )
}
