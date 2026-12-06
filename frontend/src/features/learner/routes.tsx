import { BookOpen, CircleHelp, LayoutDashboard, ScanLine } from 'lucide-react'
import type { WorkspaceRoute } from '@/app/workspace-routes'
import { HelpPage } from '@/pages/HelpPage'
import { LearnerDashboard, LearnerCheckInPage, LearnerLearningPage } from './LearnerDashboard'
export const learnerRoutes: WorkspaceRoute[] = [
  { index: true, Component: LearnerDashboard, handle: { label: 'Dashboard', icon: LayoutDashboard } },
  { path: 'check-in', Component: LearnerCheckInPage, handle: { label: 'Session check-in', icon: ScanLine } },
  { path: 'my-learning', Component: LearnerLearningPage, handle: { label: 'My learning', icon: BookOpen } },
  { path: 'help', Component: HelpPage, handle: { label: 'Help & Support', icon: CircleHelp } },
]

