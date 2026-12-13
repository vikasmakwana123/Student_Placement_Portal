export function CollegeStatusBadge({ status }) {
  return (
    <span className={`college-status college-status-${status.toLowerCase()}`}>
      {status}
    </span>
  )
}
