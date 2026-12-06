import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import { api, ApiError, errorMessage } from '@/services/api'
import type { AttendanceRow, CreateSession, Qr, Session, SessionAttendance, Verification } from '@/services/models'

type LiveQr = Qr & { deadline: number }
function useTrainerState() {
  const [verification, setVerification] = useState<Verification>({ verified: false })
  const [loading, setLoading] = useState(true)
  const [session, setSession] = useState<Session | null>(null)
  const [records, setRecords] = useState<AttendanceRow[]>([])
  const [qr, setQr] = useState<LiveQr | null>(null)
  const qrRef = useRef(qr)
  qrRef.current = qr
  const [now, setNow] = useState(Date.now())
  const [error, setError] = useState('')
  const [busy, setBusy] = useState('')
  const [qrBusy, setQrBusy] = useState(false)
  const [connected, setConnected] = useState(true)
  const [updated, setUpdated] = useState('')
  const generation = useRef(0), inFlight = useRef(false), retryAt = useRef(0), mutating = useRef(false)
  const sessionRef = useRef(session), accessRef = useRef(verification)
  sessionRef.current = session; accessRef.current = verification
  const active = session?.status === 'ACTIVE'
  const fail = useCallback((cause: unknown) => {
    if (cause instanceof DOMException && cause.name === 'AbortError') return
    setError(errorMessage(cause))
    if (cause instanceof ApiError && (cause.status === 401 || cause.code === 'CSRF_INVALID')) {
      ++generation.current; setVerification({ verified: false }); setSession(null); setQr(null); setRecords([])
    }
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    void (async () => {
      try {
        const access = await api<Verification>('/trainer/verify', { signal: controller.signal })
        if (controller.signal.aborted) return
        setVerification(access)
        if (access.verified) {
          const value = await api<Session | null>('/sessions/active', { signal: controller.signal })
          if (!controller.signal.aborted) setSession(value)
        }
      } catch (cause) { if (!controller.signal.aborted) fail(cause) }
      finally { if (!controller.signal.aborted) setLoading(false) }
    })()
    return () => { controller.abort(); ++generation.current }
  }, [fail])

  useEffect(() => {
    if (!session || !verification.verified) return
    const controller = new AbortController(), id = session.sessionId
    let timer: ReturnType<typeof setTimeout>
    async function poll() {
      const version = generation.current
      try {
        const data = await api<SessionAttendance>('/sessions/' + id + '/attendance', { signal: controller.signal })
        if (controller.signal.aborted || version !== generation.current || mutating.current) return
        setSession(data.session); setRecords(data.records); setConnected(true); setUpdated(new Date().toISOString())
        if (data.session.status !== 'ACTIVE') setQr(null)
      } catch (cause) { if (!controller.signal.aborted) { setConnected(false); fail(cause) } }
      finally { if (!controller.signal.aborted && sessionRef.current?.status === 'ACTIVE') timer = setTimeout(() => { void poll() }, 4000) }
    }
    void poll()
    return () => { controller.abort(); clearTimeout(timer) }
  }, [session?.sessionId, session?.status, verification.verified, fail])

  const refreshQr = useCallback(async () => {
    const current = sessionRef.current
    if (!current || current.status !== 'ACTIVE' || !accessRef.current.verified || inFlight.current || mutating.current) return
    const version = generation.current, requested = Date.now()
    inFlight.current = true; setQrBusy(true)
    try {
      const value = await api<Qr>('/sessions/' + current.sessionId + '/qr')
      if (generation.current !== version || sessionRef.current?.sessionId !== current.sessionId) return
      const deadline = requested + Date.parse(value.expiresAt) - Date.parse(value.serverTime)
      if (deadline <= Date.now()) { setQr(null); retryAt.current = Date.now() + 1000; return }
      setQr({ ...value, deadline }); setNow(Date.now()); retryAt.current = 0
    } catch (cause) { if (generation.current === version) { retryAt.current = Date.now() + 5000; fail(cause) } }
    finally { inFlight.current = false; setQrBusy(false) }
  }, [fail])

  useEffect(() => {
    if (!active || !verification.verified) { setQr(null); return }
    const timer = setInterval(() => {
      setNow(Date.now())
      if ((!qrRef.current || qrRef.current.deadline <= Date.now()) && Date.now() >= retryAt.current) void refreshQr()
    }, 250)
    void refreshQr()
    return () => clearInterval(timer)
  }, [active, session?.sessionId, verification.verified, refreshQr])

  async function verify(pin: string) {
    if (mutating.current) return
    mutating.current = true; setBusy('verify'); setError('')
    try {
      const access = await api<Verification>('/trainer/verify', { method: 'POST', body: { pin } })
      const value = await api<Session | null>('/sessions/active')
      setVerification(access); setSession(value)
    } catch (cause) { fail(cause) }
    finally { mutating.current = false; setBusy('') }
  }
  async function create(input: CreateSession) {
    if (mutating.current) return
    mutating.current = true; setBusy('create'); setError('')
    try {
      const value = await api<Session>('/sessions', { method: 'POST', body: input, csrfToken: verification.csrfToken })
      ++generation.current; setQr(null); setRecords([]); retryAt.current = 0; setSession(value)
    } catch (cause) { fail(cause) }
    finally { mutating.current = false; setBusy('') }
  }
  async function end() {
    if (!session || mutating.current) return
    mutating.current = true; setBusy('end'); setError(''); ++generation.current; setQr(null)
    try { setSession(await api<Session>('/sessions/' + session.sessionId + '/end', { method: 'POST', csrfToken: verification.csrfToken })) }
    catch (cause) { fail(cause) }
    finally { mutating.current = false; setBusy('') }
  }
  const remaining = qr ? Math.max(0, Math.ceil((qr.deadline - now) / 1000)) : 0
  return { verification, loading, session, active, records, qr: remaining > 0 && !busy ? qr : null, remaining, qrBusy, busy, error, setError, connected, updated, verify, create, end, refreshQr }
}
type TrainerState = ReturnType<typeof useTrainerState>
const Context = createContext<TrainerState | null>(null)
export function TrainerProvider({ children }: { children: ReactNode }) { return <Context.Provider value={useTrainerState()}>{children}</Context.Provider> }
export function useTrainer() { const value = useContext(Context); if (!value) throw new Error('Missing trainer workspace'); return value }

