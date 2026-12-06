import { useState } from 'react'
import { BookOpen, Check, Clock3, ShieldCheck } from 'lucide-react'
import { Badge, Button, ButtonLink, Card, CardBody, CardHeader, Input, Table } from '@/components/ui'
import { date, initials, normalizeId, number, time } from '@/services/format'
import { useLearner } from './LearnerContext'
import { ScannerPanel } from './ScannerPanel'

function LearnerStats() {
  const { history } = useLearner()
  return <div className="attendance-stats learner-stats"><Card className="attendance-stat"><span className="feature-icon"><BookOpen size={20} /></span><div><p>Sessions attended</p><strong>{history ? number(history.totalSessions) : '—'}</strong><small>Every session is a step forward</small></div></Card><Card className="attendance-stat"><span className="feature-icon"><Clock3 size={20} /></span><div><p>Learning hours credited</p><strong>{history ? number(history.totalHours) : '—'}</strong><small>Your attendance-based learning credit</small></div></Card></div>
}
function IdentityCard({ cameraActive }: { cameraActive: boolean }) {
  const { identity, identify, changeIdentity, busy } = useLearner()
  return <Card><CardHeader title={identity ? 'You’re ready to learn' : 'Let’s get acquainted'} description="Identify yourself to check in." /><CardBody>
    {identity ? <div className="identity-confirmed"><span className="identity-avatar">{initials(identity.learnerName)}</span><div><h3>{identity.learnerName}</h3><p>{identity.employeeId}</p></div><Badge tone="success">Ready to scan</Badge><Button variant="lite" disabled={!!busy || cameraActive} onClick={changeIdentity}>Change details</Button></div> :
    <form className="workspace-stack" onSubmit={event => { event.preventDefault(); const data = new FormData(event.currentTarget); void identify(String(data.get('employeeId')), String(data.get('learnerName'))) }}><Input name="employeeId" label="Employee ID" placeholder="e.g. DEMO001" autoComplete="username" autoCapitalize="characters" spellCheck={false} maxLength={64} onBlur={event => { event.target.value = normalizeId(event.target.value) }} required /><Input name="learnerName" label="Your name" placeholder="e.g. Jamie Chen" autoComplete="name" maxLength={120} required /><Button type="submit" disabled={!!busy}>{busy === 'identify' ? 'Getting ready…' : 'Continue'}</Button></form>}
    <p className="card-note"><ShieldCheck size={15} /> This is a demo workspace. Please use a fictional employee ID and name.</p>
  </CardBody></Card>
}
function LearningHistory() {
  const { identity, history, refreshHistory, historyLoading, updated } = useLearner()
  return <Card><CardHeader title="Your learning history" description="A little learning adds up to a lot." action={<Button size="small" variant="ghost" disabled={!identity || historyLoading} onClick={() => { void refreshHistory() }}>{historyLoading ? 'Refreshing…' : 'Refresh history'}</Button>} /><CardBody>
    <Table caption="Learning history"><thead><tr><th scope="col">Training session</th><th scope="col">Trainer</th><th scope="col">Training date</th><th scope="col">Status</th><th scope="col">Learning credit</th></tr></thead><tbody>{history?.records.map(row => <tr key={row.sessionId}><td>{row.sessionName}</td><td>{row.trainerName}</td><td>{date(row.trainingDate || row.markedAt)}</td><td><Badge tone="success">{row.attendanceStatus === 'PRESENT' ? 'Present' : row.attendanceStatus}</Badge></td><td>{number(row.creditedMinutes)} min</td></tr>)}</tbody></Table>
    {!history?.records.length && <div className="empty-state compact"><BookOpen size={28} /><h3>Your learning story starts here</h3><p>{identity ? 'Scan a session QR code to record your first check-in and learning credit.' : 'Enter your details to see your sessions and learning credit.'}</p></div>}<p className="table-note">{updated ? 'Last updated ' + time(updated) : 'Session duration is credited once at check-in.'}</p>
  </CardBody></Card>
}
export function LearnerDashboard({ section = 'dashboard' }: { section?: 'dashboard' | 'check-in' | 'learning' }) {
  const { error, confirmation } = useLearner()
  const [cameraActive, setCameraActive] = useState(false)
  return <div className="workspace-stack"><header className="workspace-intro"><h1>{section === 'dashboard' ? 'Learner dashboard' : section === 'check-in' ? 'Session check-in' : 'My learning'}</h1><p>Join a session and keep track of your learning credit.</p></header>
    {section === 'dashboard' && <section className="workspace-highlight"><div><p className="workspace-highlight__label">SESSION CHECK-IN</p><h2>Your next session starts with a scan.</h2><p>Scan your trainer’s QR code to record attendance and earn learning credit.</p></div><ButtonLink to="/learner/check-in">Check in</ButtonLink></section>}
    {error && <p role="alert" className="error-notice">{error}</p>}<LearnerStats />
    {section !== 'learning' && <div className="attendance-columns"><IdentityCard cameraActive={cameraActive} /><ScannerPanel onCameraState={setCameraActive} /></div>}
    {confirmation && <section className="confirmation" role="status"><span className="feature-icon"><Check size={25} /></span><div><h2>Attendance marked successfully</h2><p>{confirmation.sessionName}</p><small>{confirmation.learnerName} · {date(confirmation.markedAt)} at {time(confirmation.markedAt)}</small></div><strong>+{number(confirmation.creditedHours)}<small>learning hours credited</small></strong></section>}
    {section !== 'check-in' && <LearningHistory />}
    {section === 'learning' && <p><ButtonLink to="/learner/check-in" variant="ghost">Check in to a session</ButtonLink></p>}
    <p className="muted-note">Learning credit reflects the session’s configured duration, credited once at check-in. It does not verify how long you participated.</p></div>
}
export function LearnerCheckInPage() { return <LearnerDashboard section="check-in" /> }
export function LearnerLearningPage() { return <LearnerDashboard section="learning" /> }

