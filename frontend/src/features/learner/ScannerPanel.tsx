import { useEffect, useId, useRef, useState } from 'react'
import { Camera, QrCode, ShieldCheck } from 'lucide-react'
import type { Html5Qrcode } from 'html5-qrcode'
import { Badge, Button, Card, CardBody, CardHeader } from '@/components/ui'
import { useLearner } from './LearnerContext'

export function ScannerPanel({ onCameraState }: { onCameraState: (active: boolean) => void }) {
  const { identity, submitToken, busy, setError, confirmation } = useLearner()
  const [camera, setCamera] = useState<'stopped' | 'starting' | 'running' | 'stopping'>('stopped')
  const [manual, setManual] = useState(false)
  const [token, setToken] = useState('')
  const readerId = 'qr-reader-' + useId().replace(/[^a-zA-Z0-9]/g, '')
  const scanner = useRef<Html5Qrcode | null>(null), state = useRef(camera), cancelled = useRef(false), mounted = useRef(true), decoded = useRef(false)
  const stopTask = useRef<Promise<void> | null>(null)
  const onCameraStateRef = useRef(onCameraState); onCameraStateRef.current = onCameraState
  function update(next: typeof camera) { state.current = next; if (mounted.current) { setCamera(next); onCameraStateRef.current(next !== 'stopped') } }
  async function stopCamera() {
    cancelled.current = true
    if (state.current === 'starting' || state.current === 'stopped') return
    if (stopTask.current) return stopTask.current
    update('stopping')
    stopTask.current = (async () => {
      try { if (scanner.current?.isScanning) await scanner.current.stop() } catch { /* Camera may already have been interrupted. */ }
      try { scanner.current?.clear() } catch { /* A subsequent start gets a new reader. */ }
      update('stopped'); stopTask.current = null
    })()
    return stopTask.current
  }
  useEffect(() => {
    mounted.current = true
    const hide = () => { if (document.hidden) void stopCamera() }
    const leave = () => { void stopCamera() }
    document.addEventListener('visibilitychange', hide); window.addEventListener('pagehide', leave)
    return () => { mounted.current = false; cancelled.current = true; void stopCamera(); document.removeEventListener('visibilitychange', hide); window.removeEventListener('pagehide', leave); onCameraStateRef.current(false) }
  }, [])
  async function startCamera() {
    if (!identity || state.current !== 'stopped' || busy) return
    if (!window.isSecureContext || !navigator.mediaDevices?.getUserMedia) { setError('Camera scanning needs HTTPS or localhost. Use the attendance token option below.'); setManual(true); return }
    cancelled.current = false; decoded.current = false; update('starting'); setError('')
    try {
      const { Html5Qrcode } = await import('html5-qrcode')
      if (cancelled.current || !mounted.current) { update('stopped'); return }
      const instance = new Html5Qrcode(readerId, { verbose: false })
      scanner.current = instance
      await instance.start({ facingMode: 'environment' }, { fps: 10, qrbox: (width, height) => ({ width: Math.min(width, height, 300) * .78, height: Math.min(width, height, 300) * .78 }), aspectRatio: 1 }, value => {
        if (state.current !== 'running' || decoded.current) return
        decoded.current = true
        void stopCamera().then(() => { if (mounted.current) return submitToken(value); return false })
      }, () => {})
      if (cancelled.current || !mounted.current || document.hidden) {
        await instance.stop(); instance.clear(); update('stopped'); return
      }
      update('running')
    } catch (cause) {
      const message = String(cause)
      if (mounted.current) {
        setError(/NotAllowed|Permission|denied/i.test(message) ? 'Camera permission was denied. Allow camera access, or enter your trainer’s current token below.' : /NotFound|no cameras/i.test(message) ? 'No camera was found. Enter the current attendance token shared by your trainer.' : 'Unable to start the camera. Check camera access or use the attendance-token option below.')
        setManual(true)
      }
      try { scanner.current?.clear() } catch { /* Keep the manual fallback available. */ }
      update('stopped')
    }
  }
  return <Card><CardHeader title="Your seat is waiting." description="SESSION CHECK-IN" action={<Badge tone={confirmation || camera === 'running' ? 'success' : 'neutral'}>{camera === 'running' ? 'Camera is scanning' : confirmation ? 'Checked in successfully' : 'Ready when you are'}</Badge>} /><CardBody>
    {camera === 'stopped' && <div className="empty-state"><span className="empty-icon"><QrCode size={46} /></span><h3>Scan your way into the session</h3><p>Point your camera at the trainer’s QR code. We’ll handle attendance and learning credit.</p></div>}
    <div className="camera-reader" hidden={camera === 'stopped'}><div id={readerId} /><p className="muted-note">Keep the full QR code within the camera view.</p></div>
    <div className="button-row"><Button disabled={!identity || !!busy || camera !== 'stopped'} onClick={() => { void startCamera() }}><Camera size={17} />{camera === 'starting' ? 'Opening camera…' : 'Scan QR code'}</Button>{camera === 'running' && <Button variant="ghost" onClick={() => { void stopCamera() }}>Stop camera</Button>}</div>
    <p className="scanner-help">{identity ? 'Your camera is only used to scan the session QR code.' : 'Enter your details first to enable check-in.'}</p>
    <details open={manual} onToggle={event => setManual(event.currentTarget.open)} className="manual-entry"><summary>Can’t use your camera? Enter an attendance token</summary><form className="workspace-stack" onSubmit={event => { event.preventDefault(); void stopCamera().then(() => submitToken(token)).then(success => { if (success) { setToken(''); setManual(false) } }) }}><label htmlFor={readerId + '-token'}>Attendance token</label><textarea id={readerId + '-token'} value={token} onChange={event => setToken(event.target.value)} maxLength={4096} rows={3} placeholder="Paste the current token shared by your trainer" required /><Button variant="ghost" type="submit" disabled={!identity || !!busy || camera === 'starting'}>{busy === 'scan' ? 'Recording attendance…' : 'Submit token'}</Button></form></details>
    <p className="card-note"><ShieldCheck size={15} /> Attendance and learning credit are recorded once per session.</p>
  </CardBody></Card>
}

