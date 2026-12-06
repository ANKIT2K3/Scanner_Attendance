import { CalendarDays, CircleHelp, LayoutDashboard, Users } from 'lucide-react'
import type { WorkspaceRoute } from '@/app/workspace-routes'
import { HelpPage } from '@/pages/HelpPage'
import { TrainerDashboard, TrainerSessionsPage, TrainerAttendancePage } from './TrainerDashboard'
export const trainerRoutes: WorkspaceRoute[] = [
  { index: true, Component: TrainerDashboard, handle: { label: 'Dashboard', icon: LayoutDashboard } },
  { path: 'sessions', Component: TrainerSessionsPage, handle: { label: 'My sessions', icon: CalendarDays } },
  { path: 'attendance', Component: TrainerAttendancePage, handle: { label: 'Attendance', icon: Users } },
  { path: 'help', Component: HelpPage, handle: { label: 'Help & Support', icon: CircleHelp } },
]

