import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import { api, errorMessage } from '@/services/api'
import { normalizeId } from '@/services/format'
import type { Learner, LearnerHistory, ScanResult } from '@/services/models'
const identityKey = 'learnf.demo.identity.v1'
function useLearnerState() {
  const [identity, setIdentity] = useState<Learner | null>(null)
  const [history, setHistory] = useState<LearnerHistory | null>(null)
  const [confirmation, setConfirmation] = useState<ScanResult | null>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState('')
  const [historyLoading, setHistoryLoading] = useState(false)
  const [updated, setUpdated] = useState('')
  const generation = useRef(0), historyRequest = useRef(0), mutation = useRef(false)
  const mounted = useRef(true)
  useEffect(() => { mounted.current = true; return () => { mounted.current = false; ++generation.current; ++historyRequest.current } }, [])
  useEffect(() => {
    const controller = new AbortController()
    try {
      const saved = JSON.parse(localStorage.getItem(identityKey) || 'null') as Learner | null
      if (typeof saved?.employeeId === 'string' && typeof saved.learnerName === 'string') {
        setBusy('identify')
        void api<Learner>('/learners', { method: 'POST', body: saved, signal: controller.signal }).then(value => { if (!controller.signal.aborted) setIdentity(value) }).catch(cause => { if (!controller.signal.aborted) setError(errorMessage(cause)) }).finally(() => { if (!controller.signal.aborted) setBusy('') })
      }
    } catch { /* Browser storage is optional. */ }
    return () => controller.abort()
  }, [])
  const refreshHistory = useCallback(async () => {
    if (!identity) return
    const version = generation.current, request = ++historyRequest.current
    setHistoryLoading(true)
    try {
      const value = await api<LearnerHistory>('/learners/' + encodeURIComponent(identity.employeeId) + '/history')
      if (mounted.current && version === generation.current && request === historyRequest.current) { setHistory(value); setUpdated(new Date().toISOString()) }
    } catch (cause) { if (mounted.current && version === generation.current && request === historyRequest.current) setError(errorMessage(cause)) }
    finally { if (mounted.current && request === historyRequest.current) setHistoryLoading(false) }
  }, [identity])
  useEffect(() => { void refreshHistory() }, [refreshHistory])
  async function identify(employeeId: string, learnerName: string) {
    if (mutation.current) return
    mutation.current = true; setBusy('identify'); setError('')
    const version = generation.current
    try {
      const value = await api<Learner>('/learners', { method: 'POST', body: { employeeId: normalizeId(employeeId), learnerName: learnerName.trim() } })
      if (!mounted.current || version !== generation.current) return
      ++generation.current; setIdentity(value); setConfirmation(null); setHistory(null)
      try { localStorage.setItem(identityKey, JSON.stringify(value)) } catch { /* Continue without browser storage. */ }
    } catch (cause) { if (mounted.current) setError(errorMessage(cause)) }
    finally { mutation.current = false; if (mounted.current) setBusy('') }
  }
  function changeIdentity() {
    if (mutation.current) return
    ++generation.current; ++historyRequest.current; setIdentity(null); setHistory(null); setConfirmation(null); setError(''); setUpdated(''); setHistoryLoading(false)
    try { localStorage.removeItem(identityKey) } catch { /* Storage is optional. */ }
  }
  async function submitToken(rawToken: string) {
    if (!identity || mutation.current) return false
    const token = rawToken.trim()
    if (!token) { setError('Enter the current attendance token shared by your trainer.'); return false }
    mutation.current = true; setBusy('scan'); setError('')
    const version = generation.current
    try {
      const value = await api<ScanResult>('/attendance/scan', { method: 'POST', body: { token, employeeId: identity.employeeId, learnerName: identity.learnerName } })
      if (!mounted.current || version !== generation.current) return false
      setConfirmation(value); await refreshHistory(); return true
    } catch (cause) { if (mounted.current && version === generation.current) { setError(errorMessage(cause)); await refreshHistory() }; return false }
    finally { mutation.current = false; if (mounted.current) setBusy('') }
  }
  return { identity, history, confirmation, error, setError, busy, historyLoading, updated, identify, changeIdentity, refreshHistory, submitToken }
}
const Context = createContext<ReturnType<typeof useLearnerState> | null>(null)
export function LearnerProvider({ children }: { children: ReactNode }) { return <Context.Provider value={useLearnerState()}>{children}</Context.Provider> }
export function useLearner() { const value = useContext(Context); if (!value) throw new Error('Missing learner workspace'); return value }

