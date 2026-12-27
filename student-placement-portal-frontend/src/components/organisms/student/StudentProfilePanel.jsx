export function StudentProfilePanel({
  values,
  onChange,
  onSubmit,
  busy,
}) {
  return (
    <section className="student-section">
      <div className="student-section-heading">
        <div>
          <h2>Profile</h2>
          <p>Keep your contact and academic information up to date.</p>
        </div>
      </div>
      <form className="student-profile-form" onSubmit={onSubmit}>
        <label>
          Full name
          <input name="student_name" value={values.student_name} onChange={onChange} required maxLength="150" />
        </label>
        <label>
          Phone
          <input name="phone_no" value={values.phone_no} onChange={onChange} maxLength="20" />
        </label>
        <label>
          Graduation year
          <input name="graduation_year" type="number" value={values.graduation_year} onChange={onChange} min="2000" max="2100" />
        </label>
        <label>
          CGPA
          <input name="cgpa" type="number" value={values.cgpa} onChange={onChange} min="0" max="10" step="0.01" />
        </label>
        <label className="student-profile-wide">
          Address
          <input name="address" value={values.address} onChange={onChange} maxLength="2000" />
        </label>
        <label>
          LinkedIn URL
          <input name="linkedin_url" type="url" value={values.linkedin_url} onChange={onChange} maxLength="2000" />
        </label>
        <label>
          GitHub URL
          <input name="github_url" type="url" value={values.github_url} onChange={onChange} maxLength="2000" />
        </label>
        <button type="submit" className="student-primary-button" disabled={busy}>
          {busy ? 'Saving…' : 'Save profile'}
        </button>
      </form>
    </section>
  )
}
