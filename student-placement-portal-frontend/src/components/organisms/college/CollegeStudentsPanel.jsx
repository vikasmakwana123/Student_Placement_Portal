import { CollegeStatusBadge } from '../../molecules/CollegeStatusBadge'

export function CollegeStudentsPanel({
  students,
  departments,
  filters,
  onFilterChange,
  loading,
  actionId,
  onDecision,
}) {
  return (
    <section className="college-section">
      <div className="college-section-heading">
        <div>
          <h2>Students</h2>
          <p>Browse students registered with your college.</p>
        </div>
        <div className="college-filters">
          <label>
            Department
            <select name="dept_id" value={filters.dept_id} onChange={onFilterChange}>
              <option value="">All departments</option>
              {departments.map((department) => (
                <option value={department.dept_id} key={department.dept_id}>
                  {department.department_name}
                </option>
              ))}
            </select>
          </label>
          <label>
            Placement
            <select name="placement_status" value={filters.placement_status} onChange={onFilterChange}>
              <option value="">All statuses</option>
              <option value="Placed">Placed</option>
              <option value="Unplaced">Unplaced</option>
            </select>
          </label>
        </div>
      </div>
      <div className="college-table-wrap">
        <table className="college-table">
          <thead>
            <tr>
              <th scope="col">Student</th>
              <th scope="col">Department</th>
              <th scope="col">CGPA</th>
              <th scope="col">Graduation</th>
              <th scope="col">Placement</th>
              <th scope="col">Approval</th>
              <th scope="col">Review</th>
            </tr>
          </thead>
          <tbody>
            {students.map((student) => (
              <tr key={student.student_id}>
                <td data-label="Student">
                  <strong>{student.student_name}</strong>
                  <span>{student.email}</span>
                </td>
                <td data-label="Department">{student.department_name}</td>
                <td data-label="CGPA">{student.cgpa ?? '—'}</td>
                <td data-label="Graduation">{student.graduation_year}</td>
                <td data-label="Placement">
                  <CollegeStatusBadge status={student.placement_status} />
                </td>
                <td data-label="Approval">
                  <CollegeStatusBadge status={student.approval_status} />
                </td>
                <td data-label="Review">
                  {student.approval_status !== 'Approved' && (
                    <div className="college-actions">
                      <button
                        type="button"
                        disabled={actionId === `student-${student.student_id}`}
                        onClick={() => onDecision(student, 'Approved')}
                      >Approve</button>
                      {student.approval_status === 'Pending' && (
                        <button
                          className="college-action-reject"
                          type="button"
                          disabled={actionId === `student-${student.student_id}`}
                          onClick={() => onDecision(student, 'Rejected')}
                        >Reject</button>
                      )}
                    </div>
                  )}
                </td>
              </tr>
            ))}
            {!loading && students.length === 0 && (
              <tr><td className="college-empty" colSpan="7">No students match these filters.</td></tr>
            )}
          </tbody>
        </table>
        {loading && <p className="college-loading">Loading students…</p>}
      </div>
    </section>
  )
}
