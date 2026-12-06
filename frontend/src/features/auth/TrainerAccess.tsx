import { useState } from 'react'
import { LockKeyhole, ShieldCheck } from 'lucide-react'
import { Button, Card, CardBody, Input } from '@/components/ui'
import { useTrainer } from '@/features/trainer/TrainerContext'
export function TrainerAccess() {
  const { verification, verify, busy, loading } = useTrainer()
  const [pin, setPin] = useState('')
  if (loading) return <p role="status">Loading trainer workspace…</p>
  if (verification.verified) return <p className="access-notice"><ShieldCheck size={16} /> Trainer workspace unlocked. Your sessions are connected to this browser.</p>
  return <Card><CardBody><form className="access-form" onSubmit={event => { event.preventDefault(); void verify(pin).then(() => setPin('')) }}><div><h2><LockKeyhole size={18} /> Unlock your trainer workspace</h2><p>Enter the shared demo PIN to create and manage sessions.</p></div><Input label="Trainer PIN" type="password" autoComplete="current-password" value={pin} onChange={event => setPin(event.target.value)} maxLength={128} required /><Button type="submit" disabled={!!busy}>{busy === 'verify' ? 'Unlocking…' : 'Unlock workspace'}</Button></form></CardBody></Card>
}

