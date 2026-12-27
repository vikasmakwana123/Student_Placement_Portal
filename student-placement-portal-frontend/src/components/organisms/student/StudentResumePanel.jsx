import { useEffect, useRef } from 'react'

export function StudentResumePanel({
  resumeUrl,
  uploading,
  viewing,
  previewUrl,
  onUpload,
  onView,
  onClosePreview,
  onDownload,
}) {
  const previewDialog = useRef(null)

  useEffect(() => {
    const dialog = previewDialog.current
    if (previewUrl && dialog && !dialog.open) dialog.showModal()
    if (!previewUrl && dialog?.open) dialog.close()
  }, [previewUrl])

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
          <div className="student-resume-actions">
            <button type="button" className="student-secondary-button" onClick={onView} disabled={viewing}>
              {viewing ? 'Loading resume…' : 'View current resume'}
            </button>
            <button type="button" className="student-secondary-button" onClick={onDownload}>
              Download current resume
            </button>
          </div>
        )}
      </div>
      <dialog ref={previewDialog} className="student-resume-preview" onClose={onClosePreview}>
        <div className="student-resume-preview-content">
          <header>
            <h3>Resume preview</h3>
            <button type="button" className="student-secondary-button" onClick={() => previewDialog.current?.close()}>
              Close
            </button>
          </header>
          {previewUrl && <iframe src={previewUrl} title="Resume PDF preview" />}
        </div>
      </dialog>
    </section>
  )
}
