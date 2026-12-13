export function StudentResumePanel({ resumeUrl, uploading, onUpload, onDownload }) {
  function submit(event) {
    event.preventDefault()
    const file = event.currentTarget.elements.resume.files[0]
    onUpload(file)
  }

  return (
    <section className="student-section">
      <div className="student-section-heading">
        <div>
          <h2>Resume</h2>
          <p>Upload a PDF resume (maximum 2 MB). Applications save a copy of the current resume link.</p>
        </div>
      </div>
      <div className="student-resume-row">
        <form className="student-resume-form" onSubmit={submit}>
          <input name="resume" type="file" accept="application/pdf,.pdf" required />
          <button type="submit" className="student-primary-button" disabled={uploading}>
            {uploading ? 'Uploading…' : (resumeUrl ? 'Replace resume' : 'Upload resume')}
          </button>
        </form>
        {resumeUrl && (
          <button type="button" className="student-secondary-button" onClick={onDownload}>
            Download current resume
          </button>
        )}
      </div>
    </section>
  )
}
