import { workspaceLinks } from '@/app/workspace-routes'
import { TrainerProvider, useTrainer } from '@/features/trainer/TrainerContext'
import { trainerRoutes } from '@/features/trainer/routes'
import { WorkspaceLayout } from './WorkspaceLayout'
function TrainerWorkspace() { const { session } = useTrainer(); return <WorkspaceLayout label="Trainer" links={workspaceLinks('/trainer', trainerRoutes)} name={session?.trainerName || 'Trainer workspace'} /> }
export function TrainerLayout() { return <TrainerProvider><TrainerWorkspace /></TrainerProvider> }

