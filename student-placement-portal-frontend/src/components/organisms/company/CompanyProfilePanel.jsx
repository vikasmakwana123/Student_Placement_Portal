export function CompanyProfilePanel({ values, onChange, onSubmit, saving }) {
  return (
    <section className="company-section">
      <div className="company-section-heading">
        <div>
          <h2>Company profile</h2>
          <p>Recruiters and colleges use this information to identify your organization.</p>
        </div>
      </div>
      <form className="company-profile-form" onSubmit={onSubmit}>
        <label>
          Company name
          <input name="company_name" value={values.company_name} onChange={onChange} required maxLength="255" />
        </label>
        <label>
          Website
          <input name="website" type="url" value={values.website} onChange={onChange} maxLength="2000" />
        </label>
        <label>
          Contact person
          <input name="contact_person" value={values.contact_person} onChange={onChange} maxLength="150" />
        </label>
        <label>
          Contact phone
          <input name="contact_phone" value={values.contact_phone} onChange={onChange} maxLength="20" />
        </label>
        <label className="company-profile-wide">
          Company description
          <textarea name="company_description" value={values.company_description} onChange={onChange} rows="3" maxLength="5000" />
        </label>
        <button type="submit" className="company-primary-button" disabled={saving}>
          {saving ? 'Saving…' : 'Save profile'}
        </button>
      </form>
    </section>
  )
}
