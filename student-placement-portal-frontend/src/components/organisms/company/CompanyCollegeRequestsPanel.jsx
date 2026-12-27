import { useState } from 'react'

export function CompanyCollegeRequestsPanel({ requests, onRequest, submitting }) {
  const [collegeId, setCollegeId] = useState('')

  async function submit(event) {
    event.preventDefault()
    const success = await onRequest(collegeId)
    if (success) setCollegeId('')
  }

  return (
    <section className="company-section">
      <div className="company-section-heading">
        <div>
          <h2>College access</h2>
          <p>Request approval from a college before your open jobs are listed to its students.</p>
        </div>
      </div>
      <form className="company-college-request-form" onSubmit={submit}>
        <label>
          College ID
          <input
            type="number"
            min="1"
            step="1"
            value={collegeId}
            onChange={(event) => setCollegeId(event.target.value)}
            required
          />
        </label>
        <button className="company-primary-button" type="submit" disabled={submitting}>
          {submitting ? 'Requesting…' : 'Request access'}
        </button>
      </form>
      <div className="company-table-wrap">
        <table className="company-table">
          <thead>
            <tr><th>College</th><th>College ID</th><th>Status</th><th>Last updated</th></tr>
          </thead>
          <tbody>
            {requests.map((request) => (
              <tr key={request.college_id}>
                <td>{request.college_name || 'College'}</td>
                <td>{request.college_id}</td>
                <td><span className={`company-status company-status-${request.status.toLowerCase()}`}>{request.status}</span></td>
                <td>{new Date(request.reviewed_at).toLocaleDateString()}</td>
              </tr>
            ))}
            {requests.length === 0 && (
              <tr><td className="company-empty" colSpan="4">No college access requests yet.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  )
}
