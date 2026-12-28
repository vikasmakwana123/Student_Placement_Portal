import { useEffect, useRef, useState } from 'react'
import { getVisibilityColleges } from '../../../services/companyService'

const jobTypes = ['Internship', 'Full-time', 'PPO', 'Part-time']

function localDateTime(value) {
  if (!value) return ''
  const date = new Date(value)
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset())
  return date.toISOString().slice(0, 16)
}

function initialValues(job) {
  return {
    job_title: job?.job_title || '',
    job_description: job?.job_description || '',
    salary: job?.salary ?? '',
    job_type: job?.job_type || 'Full-time',
    location: job?.location || '',
    required_skills: job?.required_skills?.join(', ') || '',
    min_cgpa: job?.min_cgpa ?? '',
    application_deadline: localDateTime(job?.application_deadline),
    job_status: job?.job_status || 'Open',
    visibility_scope: job?.visibility_scope || 'ALL_COLLEGES',
    college_ids: job?.college_ids || [],
  }
}

function CompanyJobForm({ job, saving, onSave, onCancel }) {
  const [values, setValues] = useState(() => initialValues(job))

  const [colleges, setColleges] = useState([])
  const [search, setSearch] = useState('')
  const [error, setError] = useState('')
  const needsList = values.visibility_scope !== 'ALL_COLLEGES'

  // Load the college list once, when the form first appears.
  useEffect(() => {
    getVisibilityColleges()
      .then(setColleges)
      .catch(() => setError('Could not load colleges. Refresh and try again.'))
  }, [])

  // Tick adds the ID; untick removes it.
  function toggleCollege(id) {
    setError('')
    setValues((current) => ({
      ...current,
      college_ids: current.college_ids.includes(id)
        ? current.college_ids.filter((other) => other !== id)
        : [...current.college_ids, id],
    }))
  }

  function update(event) {
    const { name, value } = event.target
    setValues((current) => ({ ...current, [name]: value }))
  }

  function submit(event) {
    event.preventDefault()
    if (needsList && values.college_ids.length === 0) {
      setError('Select at least one college.')
      return
    }
    onSave({
      ...(job ? { job_id: job.job_id } : {}),
      job_title: values.job_title.trim(),
      job_description: values.job_description.trim(),
      salary: values.salary === '' ? null : Number(values.salary),
      job_type: values.job_type,
      location: values.location.trim() || null,
      required_skills: values.required_skills
        .split(',')
        .map((skill) => skill.trim())
        .filter(Boolean),
      min_cgpa: values.min_cgpa === '' ? null : Number(values.min_cgpa),
      application_deadline: new Date(values.application_deadline).toISOString(),
      ...(job ? { job_status: values.job_status } : {}),
      visibility_scope: values.visibility_scope,
      college_ids: needsList ? values.college_ids : [],
    })
  }

  return (
    <form className="company-job-form" onSubmit={submit}>
      <div className="company-section-heading">
        <div>
          <h3>{job ? 'Edit job posting' : 'Create a job posting'}</h3>
          <p>Only colleges that approve your company can show open jobs to their students.</p>
        </div>
      </div>
      <div className="company-job-form-grid">
        <label>
          Job title
          <input name="job_title" value={values.job_title} onChange={update} required maxLength="200" />
        </label>
        <label>
          Job type
          <select name="job_type" value={values.job_type} onChange={update}>
            {jobTypes.map((jobType) => <option value={jobType} key={jobType}>{jobType}</option>)}
          </select>
        </label>
        <label className="company-job-description">
          Job description
          <textarea name="job_description" value={values.job_description} onChange={update} required rows="4" maxLength="10000" />
        </label>
        <label>
          Salary (INR)
          <input name="salary" type="number" min="0" step="0.01" value={values.salary} onChange={update} />
        </label>
        <label>
          Location
          <input name="location" value={values.location} onChange={update} maxLength="150" />
        </label>
        <label>
          Required skills (comma separated)
          <input name="required_skills" value={values.required_skills} onChange={update} placeholder="Java, Spring Boot" />
        </label>
        <label>
          Minimum CGPA
          <input name="min_cgpa" type="number" min="0" max="10" step="0.01" value={values.min_cgpa} onChange={update} />
        </label>
        <label>
          Application deadline
          <input name="application_deadline" type="datetime-local" value={values.application_deadline} onChange={update} required />
        </label>
        {job && (
          <label>
            Posting status
            <select name="job_status" value={values.job_status} onChange={update}>
              <option value="Open">Open</option>
              <option value="Closed">Closed</option>
            </select>
          </label>
        )}
      </div>
      <fieldset className="company-job-visibility">
        <legend>Who can see this job?</legend>
        <div className="company-visibility-options">
          {[
            ['ALL_COLLEGES', 'All eligible colleges'],
            ['SELECTED_COLLEGES', 'Only selected colleges'],
            ['EXCLUDE_SELECTED_COLLEGES', 'All eligible colleges except selected colleges'],
          ].map(([value, label]) => (
            <label
              className={`company-visibility-option${values.visibility_scope === value ? ' is-selected' : ''}`}
              key={value}
            >
              <input
                className="company-visibility-radio"
                type="radio"
                name="visibility_scope"
                value={value}
                checked={values.visibility_scope === value}
                onChange={update}
              />
              <span>{label}</span>
            </label>
          ))}
        </div>
        {needsList && (
          <>
            <p className="company-visibility-note">
              Only colleges that have approved your company are available here.
            </p>
            <input
              className="company-visibility-search"
              type="search"
              aria-label="Search colleges"
              placeholder="Search colleges"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
            <div className="company-visibility-colleges">
              {colleges
                .filter((college) => college.college_name.toLowerCase().includes(search.toLowerCase()))
                .map((college) => (
                  <label className="company-visibility-college" key={college.college_id}>
                    <input
                      type="checkbox"
                      checked={values.college_ids.includes(college.college_id)}
                      onChange={() => toggleCollege(college.college_id)}
                    />
                    <span>{college.college_name}</span>
                    <small>{college.company_access_status}</small>
                  </label>
                ))}
            </div>
            <p className="company-visibility-count">{values.college_ids.length} selected</p>
          </>
        )}
        {error && <p className="company-visibility-error" role="alert">{error}</p>}
      </fieldset>
      <div className="company-form-actions">
        <button className="company-primary-button" type="submit" disabled={saving}>
          {saving ? 'Saving…' : (job ? 'Save changes' : 'Publish job')}
        </button>
        {job && <button className="company-secondary-button" type="button" onClick={onCancel}>Cancel edit</button>}
      </div>
    </form>
  )
}

export function CompanyJobsPanel({
  jobs,
  saving,
  closingJobId,
  selectedJobId,
  onSave,
  onClose,
  onApplicants,
}) {
  const [editingJob, setEditingJob] = useState(null)
  const jobFormRef = useRef(null)

  useEffect(() => {
    if (editingJob) {
      jobFormRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }
  }, [editingJob])

  async function save(details) {
    const success = await onSave(details)
    if (success) setEditingJob(null)
  }

  return (
    <section className="company-section">
      <div className="company-job-editor" ref={jobFormRef}>
        {!editingJob && (
          <CompanyJobForm
            key="new-job"
            job={null}
            saving={saving}
            onSave={save}
            onCancel={() => setEditingJob(null)}
          />
        )}
        {editingJob && (
          <CompanyJobForm
            key={`job-${editingJob.job_id}`}
            job={editingJob}
            saving={saving}
            onSave={save}
            onCancel={() => setEditingJob(null)}
          />
        )}
      </div>
      <div className="company-section-heading company-jobs-heading">
        <div>
          <h2>Your job postings</h2>
          <p>Track applications, edit job details, or close a posting without deleting applicant history.</p>
        </div>
      </div>
      <div className="company-job-list">
        {jobs.map((job) => (
          <article className="company-job-card" key={job.job_id}>
            <div className="company-job-card-heading">
              <div>
                <h3>{job.job_title}</h3>
                <p>{job.job_type} · {job.location || 'Location not specified'}</p>
              </div>
              <span className={`company-status company-status-${job.job_status.toLowerCase()}`}>{job.job_status}</span>
            </div>
            <p className="company-job-description-copy">{job.job_description}</p>
            <div className="company-job-meta">
              <span>{job.salary == null ? 'Salary not listed' : `₹${Number(job.salary).toLocaleString('en-IN')}`}</span>
              <span>Minimum CGPA: {job.min_cgpa ?? '0'}</span>
              <span>Deadline: {new Date(job.application_deadline).toLocaleString()}</span>
              <span>{job.application_count} application{job.application_count === 1 ? '' : 's'}</span>
              {job.required_skills.map((skill) => <span key={skill}>{skill}</span>)}
            </div>
            <div className="company-job-actions">
              <button
                type="button"
                className="company-primary-button"
                onClick={() => onApplicants(job)}
              >
                {selectedJobId === job.job_id ? 'Refresh applicants' : 'View applicants'}
              </button>
              <button type="button" className="company-secondary-button" onClick={() => setEditingJob(job)}>Edit</button>
              {job.job_status === 'Open' && (
                <button
                  type="button"
                  className="company-danger-button"
                  disabled={closingJobId === job.job_id}
                  onClick={() => onClose(job)}
                >{closingJobId === job.job_id ? 'Closing…' : 'Close posting'}</button>
              )}
            </div>
          </article>
        ))}
        {jobs.length === 0 && <p className="company-empty">You have not posted any jobs yet.</p>}
      </div>
    </section>
  )
}
