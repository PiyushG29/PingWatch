export type Role = 'OWNER' | 'ADMIN' | 'EDITOR' | 'VIEWER'
export type Status = 'UP' | 'DOWN' | 'UNKNOWN' | 'PAUSED'
export interface User { id: number; name: string; email: string }
export interface Project { id: number; name: string; role: Role; upCount: number; downCount: number }
export interface Monitor {
  id: number; projectId: number; name: string; url: string; active: boolean
  status: Status; priority: 1 | 2 | 3; intervalSeconds: number; timeoutSeconds: number
  lastCheckedAt: string | null; responseMs: number | null
}
export interface MonitorInput { name: string; url: string; priority: 1 | 2 | 3; intervalSeconds: number; timeoutSeconds: number }
export interface Incident {
  id: number; monitorId: number; monitorName: string; status: 'ONGOING' | 'RESOLVED'
  startedAt: string; resolvedAt: string | null; updates?: Note[]
}
export interface Note { id: number; authorId: number | null; authorName: string; message: string; createdAt: string }
export interface Member { userId: number; name: string; email: string; role: Role }
export interface Invite { id: number; email: string; role: Role; expiresAt: string }
export interface Page { id: number; slug: string; title: string; monitorIds: number[] }
export interface Check { id: number; statusCode: number | null; responseMs: number; success: boolean; checkedAt: string; errorMessage: string | null }
export interface Point { atTime: string; totalChecks: number; failedChecks: number; avgResponseMs: number | null }
export interface Stats { uptime: number; averageMs: number; points: Point[] }
export interface Dashboard { total: number; up: number; down: number; paused: number; averageMs: number; monitors: Monitor[]; incidents: Incident[] }
export interface Paged<T> { items: T[]; total: number; page: number; size: number }
export interface PublicMonitor { name: string; status: Status; uptime: number; incidents: { status: string; startedAt: string; resolvedAt: string | null }[] }
export interface PublicPage { title: string; status: string; monitors: PublicMonitor[] }
