export function AlertMessage({ type = 'error', children }) {
  if (!children) return null
  const className = type === 'notice' ? 'notice' : 'alert'
  return <div className={className} role={type === 'notice' ? 'status' : 'alert'}>{children}</div>
}
