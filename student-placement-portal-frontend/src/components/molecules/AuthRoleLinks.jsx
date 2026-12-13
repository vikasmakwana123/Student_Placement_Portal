import { Link } from 'react-router-dom'

const roleOptions = [
  { slug: 'student', label: 'Student' },
  { slug: 'college', label: 'College' },
  { slug: 'company', label: 'Company' },
  { slug: 'admin', label: 'Admin' },
]

export function AuthRoleLinks({ page = 'login', currentRole }) {
  return (
    <nav className="role-links" aria-label="Choose account type">
      {roleOptions
        .filter((role) => role.slug !== currentRole)
        .map((role) => (
          <Link key={role.slug} to={`/auth/${page}/${role.slug}`}>{role.label}</Link>
        ))}
    </nav>
  )
}
