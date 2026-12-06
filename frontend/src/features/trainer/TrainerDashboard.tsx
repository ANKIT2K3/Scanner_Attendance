import { useState } from 'react'
import { BookOpen, Clock3, Copy, Expand, Plus, QrCode, RefreshCw, ShieldCheck, Users } from 'lucide-react'
import { Badge, Button, ButtonLink, Card, CardBody, CardHeader, Input, Modal, Table } from '@/components/ui'
import { TrainerAccess } from '@/features/auth/TrainerAccess'
import { date, number, time } from '@/services/format'
import { errorMessage } from '@/services/api'
import { useTrainer } from './TrainerContext'

export function TrainerStats() {
  const { session, records } = useTrainer()
  return <div className="attendance-stats"><Stat icon={<Users size={20} />} label="Learners present" value={number(records.length)} hint="Checked in to this session" /><Stat icon={<Clock3 size={20} />} label="Session duration" value={session ? session.durationMinutes + ' min' : '—'} hint="Credit per learner" /><Stat icon={<BookOpen size={20} />} label="Learning hours credited" value={number(records.reduce((sum, row) => sum + row.creditedMinutes, 0) / 60)} hint="Across all attendees" /></div>
}
export function Stat({ icon, label, value, hint }: { icon: React.ReactNode; label: string; value: string; hint: string }) {
  return <Card className="attendance-stat"><span className="feature-icon">{icon}</span><div><p>{label}</p><strong>{value}</strong><small>{hint}</small></div></Card>
}
function SessionControl() {
  const { session, active, create, end, busy } = useTrainer()
  const [confirm, setConfirm] = useState(false)
  return <Card><CardHeader title={active ? 'Session in progress' : 'Create a session'} description="Manage your classroom training." /><CardBody>
    {active && session ? <div className="workspace-stack"><div><p className="overline">CURRENT SESSION</p><h3>{session.sessionName}</h3><p>Hosted by {session.trainerName}</p></div><dl className="session-facts"><div><dt>Duration</dt><dd>{session.durationMinutes} minutes</dd></div><div><dt>Started at</dt><dd>{time(session.startedAt)}</dd></div><div><dt>Status</dt><dd><Badge tone="success">Active</Badge></dd></div></dl><Button className="button-danger" disabled={!!busy} onClick={() => setConfirm(true)}>End session</Button><p className="muted-note">Ending the session closes attendance immediately.</p></div> :
    <form className="workspace-stack" onSubmit={event => { event.preventDefault(); const data = new FormData(event.currentTarget); void create({ trainerName: String(data.get('trainerName')).trim(), sessionName: String(data.get('sessionName')).trim(), durationMinutes: Number(data.get('durationMinutes')) }) }}>
      <Input name="trainerName" label="Trainer name" autoComplete="name" placeholder="e.g. Alex Morgan" maxLength={120} required /><Input name="sessionName" label="Training session name" placeholder="e.g. Introduction to Spring Boot" maxLength={180} required /><Input name="durationMinutes" label="Training duration (minutes)" type="number" min={1} max={1440} step={1} defaultValue={60} hint="Credited once to each learner who checks in." required /><Button type="submit" disabled={!!busy}><Plus size={17} />{busy === 'create' ? 'Starting session…' : 'Start session'}</Button>
    </form>}
    <p className="card-note"><ShieldCheck size={15} /> One scan. One attendance record. Learning credit is recorded automatically.</p>
    <Modal open={confirm} onClose={() => { if (!busy) setConfirm(false) }} title="End this session?" description="New check-ins will close immediately. Recorded attendance and learning credits will be preserved." footer={<><Button variant="ghost" disabled={!!busy} onClick={() => setConfirm(false)}>Keep session open</Button><Button className="button-danger" disabled={!!busy} onClick={() => { void end().then(() => setConfirm(false)) }}>{busy === 'end' ? 'Ending…' : 'End session'}</Button></>}><p>Make sure everyone has checked in before ending your session.</p></Modal>
  </CardBody></Card>
}
function QrPanel() {
  const { active, session, qr, remaining, qrBusy, refreshQr, setError } = useTrainer()
  const [fullscreen, setFullscreen] = useState(false)
  const [copied, setCopied] = useState(false)
  async function copy() {
    if (!qr || qr.deadline <= Date.now()) return
    try { await navigator.clipboard.writeText(qr.token); setCopied(true); setTimeout(() => setCopied(false), 3000) } catch (cause) { setError(errorMessage(cause)) }
  }
  return <Card className="qr-card"><CardHeader title="Scan. Check in. Learn." description="SESSION CHECK-IN" action={<Badge tone={active ? 'success' : 'neutral'}>{active ? 'Session active' : session ? 'Session completed' : 'No active session'}</Badge>} /><CardBody>
    {active ? <div className="qr-live"><p>Open the <strong>Learner dashboard</strong> on your phone and scan below.</p><div className="qr-image">{qr ? <img src={qr.qrImageDataUrl} alt="Active session attendance QR code" width={280} height={280} /> : <p role="status">Generating a secure QR…</p>}</div><p aria-live="off">{qr ? 'Refreshes in ' + remaining + 's' : 'Refreshing QR…'}</p><progress max={30} value={remaining} aria-label="QR validity" /><div className="button-row"><Button variant="ghost" size="small" disabled={qrBusy} onClick={() => { void refreshQr() }}><RefreshCw size={15} />Refresh QR</Button><Button variant="ghost" size="small" onClick={() => setFullscreen(true)}><Expand size={15} />Fullscreen</Button><Button variant="lite" size="small" disabled={!qr} onClick={() => { void copy() }}><Copy size={15} />{copied ? 'Copied' : 'Copy token'}</Button></div></div> :
    <div className="empty-state"><span className="empty-icon"><QrCode size={46} /></span><h3>{session ? 'Session completed' : 'Your session starts with a scan'}</h3><p>{session ? 'Attendance and learning credits are saved. Create a new session when you’re ready.' : 'Start a training session to generate a secure QR code for your learners.'}</p><Badge>Automatically refreshes every 30 seconds</Badge></div>}
    <p className="card-note"><ShieldCheck size={15} /> Signed securely. Valid for 30 seconds. Unique to your session.</p>
    <Modal open={fullscreen && active} onClose={() => setFullscreen(false)} title={session?.sessionName || 'Session check-in'} description="Open the Learner dashboard on your phone to scan."><div className="projection">{qr ? <img src={qr.qrImageDataUrl} alt="Fullscreen attendance QR code" /> : <p>Refreshing QR…</p>}<p>{qr ? 'QR refreshes in ' + remaining + ' seconds' : 'Preparing QR…'}</p></div></Modal>
  </CardBody></Card>
}
export function TrainerAttendance() {
  const { records, active, connected, updated } = useTrainer()
  return <Card><CardHeader title={'Live attendance · ' + records.length} description="Every check-in, right as it happens." action={<Badge tone={!connected ? 'danger' : active ? 'success' : 'neutral'}>{!connected ? 'Connection interrupted' : active ? 'Live · updates every 4s' : 'No active session'}</Badge>} /><CardBody><Table caption="Session attendance"><thead><tr><th scope="col">Employee ID</th><th scope="col">Learner name</th><th scope="col">Check-in time</th><th scope="col">Status</th><th scope="col">Learning credit</th></tr></thead><tbody>{records.map(row => <tr key={row.employeeId}><td>{row.employeeId}</td><td>{row.learnerName}</td><td>{time(row.markedAt)}</td><td><Badge tone="success">{row.attendanceStatus === 'PRESENT' ? 'Present' : row.attendanceStatus}</Badge></td><td>{number(row.creditedMinutes)} min</td></tr>)}</tbody></Table>{!records.length && <div className="empty-state compact"><Users size={28} /><h3>No check-ins yet</h3><p>Learners will appear here as soon as they scan your session’s QR code.</p></div>}<p className="table-note">{updated ? 'Last updated ' + time(updated) : 'Attendance updates automatically during an active session.'}</p></CardBody></Card>
}
export function TrainerDashboard({ section = 'dashboard' }: { section?: 'dashboard' | 'sessions' | 'attendance' }) {
  const { verification, error } = useTrainer()
  return <div className="workspace-stack"><header className="workspace-intro"><h1>{section === 'dashboard' ? 'Trainer dashboard' : section === 'sessions' ? 'My sessions' : 'Attendance'}</h1><p>Manage your training sessions and track attendance.</p><span className="today">{date(new Date(), { weekday: 'long' })}</span></header>
    {section === 'dashboard' && <section className="workspace-highlight"><div><p className="workspace-highlight__label">CLASSROOM ATTENDANCE</p><h2>Ready for your next training session?</h2><p>Create a session, share the QR code, and follow every check-in live.</p></div><ButtonLink to="/trainer/sessions">Create a session</ButtonLink></section>}
    {error && <p className="error-notice" role="alert">{error}</p>}<TrainerAccess />
    {verification.verified && <>{section !== 'sessions' && <TrainerStats />}{section !== 'attendance' && <div className="attendance-columns"><SessionControl /><QrPanel /></div>}{section !== 'sessions' && <TrainerAttendance />}</>}
    <p className="muted-note">Demo only. Please use fictional employee details.</p></div>
}
export function TrainerSessionsPage() { return <TrainerDashboard section="sessions" /> }
export function TrainerAttendancePage() { return <TrainerDashboard section="attendance" /> }

