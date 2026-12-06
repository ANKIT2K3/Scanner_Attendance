export interface Verification { verified: boolean; csrfToken?: string }
export interface Session { sessionId: string; sessionName: string; trainerName: string; durationMinutes: number; status: string; startedAt: string; endedAt?: string; presentCount: number }
export interface Qr { token: string; qrImageDataUrl: string; expiresAt: string; serverTime: string; validForSeconds: number }
export interface AttendanceRow { employeeId: string; learnerName: string; markedAt: string; attendanceStatus: string; creditedMinutes: number }
export interface SessionAttendance { session: Session; records: AttendanceRow[] }
export interface Learner { employeeId: string; learnerName: string }
export interface HistoryRow { sessionId: string; sessionName: string; trainerName: string; trainingDate: string; markedAt: string; attendanceStatus: string; creditedMinutes: number }
export interface LearnerHistory { totalSessions: number; totalMinutes: number; totalHours: number; records: HistoryRow[] }
export interface ScanResult { sessionName: string; learnerName: string; markedAt: string; creditedMinutes: number; creditedHours: number }
export interface CreateSession { trainerName: string; sessionName: string; durationMinutes: number }

