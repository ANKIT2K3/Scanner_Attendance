import { workspaceLinks } from '@/app/workspace-routes'
import { LearnerProvider, useLearner } from '@/features/learner/LearnerContext'
import { learnerRoutes } from '@/features/learner/routes'
import { WorkspaceLayout } from './WorkspaceLayout'
function LearnerWorkspace() { const { identity } = useLearner(); return <WorkspaceLayout label="Learner" links={workspaceLinks('/learner', learnerRoutes)} name={identity?.learnerName || 'Learner workspace'} /> }
export function LearnerLayout() { return <LearnerProvider><LearnerWorkspace /></LearnerProvider> }

