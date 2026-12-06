import { Card, CardHeader, CardBody } from '@/components/ui'
export function HelpPage() {
  return <div className="workspace-stack"><header className="workspace-intro"><h1>Help &amp; Support</h1><p>A quick guide to classroom attendance.</p></header>
    <Card><CardHeader title="For trainers" /><CardBody><p>Unlock your workspace with the configured trainer PIN. Create a session with its name and duration, then display the rotating QR code. Attendance updates every four seconds. End the session to close check-in; recorded credits remain saved.</p></CardBody></Card>
    <Card><CardHeader title="For learners" /><CardBody><p>Enter a fictional employee ID and name, then scan your trainer’s QR. Camera access requires HTTPS or localhost. If a camera is unavailable, paste the current token supplied by the trainer. Learning credit is awarded once per session and appears in My learning.</p></CardBody></Card>
    <p className="muted-note">Demo only. Identity is self-asserted and learning credit reflects the configured duration, not time spent participating.</p></div>
}

