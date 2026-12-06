import { useEffect, useId, useState } from 'react'
import { Menu, X } from 'lucide-react'
import { matchPath, Outlet, useLocation } from 'react-router-dom'
import { Button, Navbar, Sidebar } from '@/components/ui'
import type { SidebarLink } from '@/components/ui'
import { PortalSwitcher } from '@/features/auth/PortalSwitcher'
import { initials } from '@/services/format'
import './layouts.css'

export function WorkspaceLayout({ label, links, name }: { label: string; links: SidebarLink[]; name: string }) {
  const sidebarId = useId()
  const [menuOpen, setMenuOpen] = useState(false)
  const { pathname } = useLocation()
  const active = links.find(({ to, end }) => matchPath({ path: to, end: end ?? false }, pathname))
  useEffect(() => { document.title = (active?.label || label) + ' · LMS Attendance'; setMenuOpen(false) }, [pathname, active?.label, label])
  useEffect(() => {
    const close = (event: KeyboardEvent) => { if (event.key === 'Escape') setMenuOpen(false) }
    document.addEventListener('keydown', close)
    return () => document.removeEventListener('keydown', close)
  }, [])
  return <div className="workspace-shell">
    <a href="#main-content" className="skip-link">Skip to content</a>
    <Navbar className="workspace-navbar" leading={<>
      <Button className="workspace-navbar__menu" size="icon" variant="ghost" aria-label={menuOpen ? 'Close navigation' : 'Open navigation'} aria-controls={sidebarId} aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)}>{menuOpen ? <X size={20} /> : <Menu size={20} />}</Button>
      <span className="workspace-navbar__title">{active?.label || label}</span>
    </>} actions={<PortalSwitcher />} />
    <Sidebar id={sidebarId} expanded={menuOpen} label={label} links={links} onNavigate={() => setMenuOpen(false)} footer={<div className="workspace-user"><span className="workspace-user__avatar" aria-hidden="true">{initials(name)}</span><div><strong>{name}</strong><p>{label} workspace</p></div></div>} />
    <main className="workspace-view" id="main-content" tabIndex={-1}><Outlet /></main>
  </div>
}

