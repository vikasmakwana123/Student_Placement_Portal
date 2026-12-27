const currency = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 0,
})

const metrics = [
  ['total_students', 'Total students'],
  ['placed_students', 'Placed students'],
  ['placement_percentage', 'Placement rate', '%'],
  ['highest_package', 'Highest package', 'currency'],
  ['average_package', 'Average package', 'currency'],
]

export function CollegeAnalyticsPanel({ analytics, loading }) {
  return (
    <>
      <section className="college-metrics" aria-label="Placement analytics">
        {metrics.map(([key, label, format]) => (
          <article className="college-metric" key={key}>
            <span>{label}</span>
            <strong>{loading ? '—' : formatMetric(analytics?.[key], format)}</strong>
          </article>
        ))}
      </section>
      <section className="college-section">
        <div className="college-section-heading">
          <div>
            <h2>Department placement breakdown</h2>
            <p>Placement outcomes for each department.</p>
          </div>
        </div>
        <div className="college-breakdown">
          {(analytics?.department_breakdown || []).map((department) => {
            const percentage = department.total
              ? Math.round((department.placed / department.total) * 100)
              : 0
            return (
              <article className="college-breakdown-row" key={department.department_name}>
                <div className="college-breakdown-copy">
                  <strong>{department.department_name}</strong>
                  <span>{department.placed} of {department.total} placed</span>
                  <b>{percentage}%</b>
                </div>
                <div className="college-progress" aria-label={`${percentage}% placed`}>
                  <span style={{ width: `${percentage}%` }} />
                </div>
              </article>
            )
          })}
          {!loading && !analytics?.department_breakdown?.length && (
            <p className="college-empty">Add departments to see the breakdown.</p>
          )}
        </div>
      </section>
    </>
  )
}

function formatMetric(value, format) {
  if (value == null) return format === '%' ? '0%' : '—'
  if (format === 'currency') return currency.format(value)
  return `${value.toLocaleString()}${format || ''}`
}
