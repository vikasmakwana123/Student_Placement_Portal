export function Button({ children, variant = 'primary', className = '', ...props }) {
  const classes = [variant === 'secondary' ? 'secondary-button' : 'primary-button', className]
    .filter(Boolean)
    .join(' ')

  return <button className={classes} {...props}>{children}</button>
}
