import { useState } from 'react'

const currency = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 0,
})

const initialFilters = { job_type: '', location: '', min_salary: '', search: '' }

export function StudentJobsPanel({
  jobs,
  loading,
  applyingJobId,
  skillGapJobId,
  skillGap,
  onSearch,
  onApply,
  onAnalyze,
}) {
  const [filters, setFilters] = useState(initialFilters)

  function update(event) {
    const { name, value } = event.target
    setFilters((current) => ({ ...current, [name]: value }))
  }

  function submit(event) {
    event.preventDefault()
    onSearch(filters)
  }

  return (
    <section className="student-section">
      <div className="student-section-heading">
        <div>
          <h2>Eligible jobs</h2>
          <p>Jobs are shown only from companies approved for your college.</p>
        </div>
      </div>
      <form className="student-job-filters" onSubmit={submit}>
        <label>
          Search
          <input name="search" value={filters.search} onChange={update} placeholder="Role, company, skill" />
        </label>
        <label>
          Job type
          <select name="job_type" value={filters.job_type} onChange={update}>
            <option value="">All types</option>
            <option value="Internship">Internship</option>
            <option value="Full-time">Full-time</option>
            <option value="PPO">PPO</option>
            <option value="Part-time">Part-time</option>
          </select>
        </label>
        <label>
          Location
          <input name="location" value={filters.location} onChange={update} />
        </label>
        <label>
          Minimum salary
          <input name="min_salary" type="number" min="0" step="1" value={filters.min_salary} onChange={update} />
        </label>
        <button className="student-primary-button" type="submit">Search jobs</button>
      </form>
      <div className="student-job-list">
        {jobs.map((job) => (
          <article className="student-job-card" key={job.job_id}>
            <div className="student-job-heading">
              <div>
                <h3>{job.job_title}</h3>
                <p>{job.company_name} · {job.location || 'Location not specified'}</p>
              </div>
              <strong>{job.salary == null ? 'Salary not listed' : currency.format(job.salary)}</strong>
            </div>
            <p className="student-job-description">{job.job_description}</p>
            <div className="student-job-tags">
              <span>{job.job_type}</span>
              <span>Minimum CGPA: {job.min_cgpa ?? '—'}</span>
              <span>Deadline: {new Date(job.application_deadline).toLocaleDateString()}</span>
              {job.required_skills.map((skill) => <span key={skill}>{skill}</span>)}
            </div>
            <div className="student-job-actions">
              <button
                type="button"
                className="student-primary-button"
                disabled={!job.is_eligible || applyingJobId === job.job_id}
                onClick={() => onApply(job)}
              >
                {applyingJobId === job.job_id ? 'Applying…' : (job.is_eligible ? 'Apply' : 'CGPA requirement not met')}
              </button>
              <button
                type="button"
                className="student-secondary-button"
                disabled={skillGapJobId === job.job_id}
                onClick={() => onAnalyze(job)}
              >
                {skillGapJobId === job.job_id ? 'Analyzing…' : 'Skill gap'}
              </button>
            </div>
            {skillGap?.job_id === job.job_id && (
              <div className="student-skill-gap">
                <strong>{skillGap.match_percentage}% skill match</strong>
                <p>Matched: {skillGap.matched_skills.map((skill) => skill.skill_name).join(', ') || 'None yet'}</p>
                <p>Missing: {skillGap.missing_skills.join(', ') || 'No required skills missing'}</p>
              </div>
            )}
          </article>
        ))}
        {!loading && jobs.length === 0 && <p className="student-empty">No jobs match these filters.</p>}
        {loading && <p className="student-empty">Loading jobs…</p>}
      </div>
    </section>
  )
}
