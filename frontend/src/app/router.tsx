import { createBrowserRouter, Navigate, Outlet, ScrollRestoration } from 'react-router-dom'
import { TrainerLayout } from '@/layouts/TrainerLayout'
import { LearnerLayout } from '@/layouts/LearnerLayout'
import { trainerRoutes } from '@/features/trainer/routes'
import { learnerRoutes } from '@/features/learner/routes'
import { NotFoundPage } from '@/pages/NotFoundPage'
function RootRoute() { return <><Outlet /><ScrollRestoration /></> }
export const router = createBrowserRouter([{ element: <RootRoute />, children: [
  { index: true, element: <Navigate to="/trainer" replace /> },
  { path: '/trainer', Component: TrainerLayout, children: trainerRoutes },
  { path: '/learner', Component: LearnerLayout, children: learnerRoutes },
  { path: '*', Component: NotFoundPage },
] }])

