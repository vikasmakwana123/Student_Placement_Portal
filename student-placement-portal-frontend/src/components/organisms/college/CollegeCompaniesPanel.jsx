import { CollegeStatusBadge } from '../../molecules/CollegeStatusBadge'

export function CollegeCompaniesPanel({ companies, loading, actionId, onDecision }) {
  return (
    <section className="college-section">
      <div className="college-section-heading">
        <div>
          <h2>Company access requests</h2>
          <p>Approve companies before their jobs are visible to your students.</p>
        </div>
      </div>
      <div className="college-table-wrap">
        <table className="college-table">
          <thead>
            <tr>
              <th scope="col">Company</th>
              <th scope="col">Contact</th>
              <th scope="col">Status</th>
              <th scope="col"><span className="college-visually-hidden">Actions</span></th>
            </tr>
          </thead>
          <tbody>
            {companies.map((company) => (
              <tr key={company.company_id}>
                <td data-label="Company">
                  <strong>{company.company_name}</strong>
                  <span>{company.email}</span>
                </td>
                <td data-label="Contact">
                  {company.contact_person || '—'}
                  {company.contact_phone && <span>{company.contact_phone}</span>}
                </td>
                <td data-label="Status"><CollegeStatusBadge status={company.status} /></td>
                <td className="college-actions">
                  {company.status !== 'Approved' && (
                    <button
                      type="button"
                      disabled={actionId === `company-${company.company_id}`}
                      onClick={() => onDecision(company, 'Approved')}
                    >Approve</button>
                  )}
                  {company.status !== 'Rejected' && (
                    <button
                      type="button"
                      className="college-action-reject"
                      disabled={actionId === `company-${company.company_id}`}
                      onClick={() => onDecision(company, 'Rejected')}
                    >Reject</button>
                  )}
                </td>
              </tr>
            ))}
            {!loading && companies.length === 0 && (
              <tr><td className="college-empty" colSpan="4">No company requests yet.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  )
}
