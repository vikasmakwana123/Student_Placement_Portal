import { Link } from 'react-router-dom'

export function Brand({ mobile = false }) {
  return (
    <Link className={mobile ? 'mobile-brand' : 'brand'} to="/" aria-label="CampusConnect home">
      <span className="brand-mark">C</span>
      <span>campus<span className="brand-light">connect</span></span>
    </Link>
  )
}
