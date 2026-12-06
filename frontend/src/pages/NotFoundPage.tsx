import { ButtonLink, Card, CardBody } from '@/components/ui'
export function NotFoundPage() { return <Card><CardBody className="workspace-stack"><h1>Page not found</h1><p>Check the address or return to a dashboard.</p><div><ButtonLink to="/trainer">Trainer dashboard</ButtonLink> <ButtonLink to="/learner" variant="ghost">Learner dashboard</ButtonLink></div></CardBody></Card> }

