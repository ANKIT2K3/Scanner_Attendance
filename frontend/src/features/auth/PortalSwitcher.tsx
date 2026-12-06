import { Link, useLocation } from 'react-router-dom'
export function PortalSwitcher() {
  const { pathname } = useLocation()
  return <nav className="portal-switch" aria-label="Switch portal"><span>View as</span><Link to="/trainer" aria-current={pathname.startsWith('/trainer') ? 'page' : undefined}>Trainer</Link><Link to="/learner" aria-current={pathname.startsWith('/learner') ? 'page' : undefined}>Learner</Link></nav>
}

