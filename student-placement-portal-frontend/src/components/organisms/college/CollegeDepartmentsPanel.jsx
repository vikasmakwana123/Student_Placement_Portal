export function CollegeDepartmentsPanel({
  departments,
  loading,
  name,
  onNameChange,
  onCreate,
  creating,
  actionId,
  onDelete,
}) {
  return (
    <section className="college-section">
      <div className="college-section-heading">
        <div>
          <h2>Departments</h2>
          <p>Manage departments used for student registration.</p>
        </div>
      </div>
      <form className="college-add-department" onSubmit={onCreate}>
        <label htmlFor="department-name">Department name</label>
        <input
          id="department-name"
          value={name}
          onChange={(event) => onNameChange(event.target.value)}
          maxLength="150"
          required
        />
        <button type="submit" disabled={creating}>
          {creating ? 'Adding…' : 'Add department'}
        </button>
      </form>
      <div className="college-list">
        {departments.map((department) => (
          <div className="college-list-row" key={department.dept_id}>
            <div className="college-department-info">
              <span>{department.department_name}</span>
              <small>Department ID: <code>{department.dept_id}</code></small>
            </div>
            <button
              type="button"
              className="college-delete"
              disabled={actionId === `department-${department.dept_id}`}
              onClick={() => onDelete(department)}
            >Delete</button>
          </div>
        ))}
        {!loading && departments.length === 0 && (
          <p className="college-empty">No departments yet. Add one to get started.</p>
        )}
      </div>
    </section>
  )
}
