import { api } from './client'
import type { User, Project, Monitor, MonitorInput, Incident, Member, Invite, Role, Page, Check, Stats, Dashboard, Paged, PublicPage } from '../types/models'

export const authApi = {
  me: () => api.get<User>('/auth/me'),
  login: (email: string, password: string) => api.post<User>('/auth/login', { email, password }),
  register: (name: string, email: string, password: string) => api.post<User>('/auth/register', { name, email, password }),
  logout: () => api.post('/auth/logout'),
  profile: (data: { name: string; currentPassword?: string; password?: string }) => api.put<User>('/users/me', data),
  delete: () => api.delete('/users/me')
}
export const projectApi = {
  list: () => api.get<Project[]>('/projects'),
  get: (id: number) => api.get<Project>('/projects/' + id),
  create: (name: string) => api.post<Project>('/projects', { name }),
  rename: (id: number, name: string) => api.put('/projects/' + id, { name }),
  delete: (id: number) => api.delete('/projects/' + id),
  dashboard: (id: number) => api.get<Dashboard>(`/projects/${id}/dashboard`),
  members: (id: number) => api.get<Member[]>(`/projects/${id}/members`),
  role: (id: number, u: number, role: Role) => api.patch(`/projects/${id}/members/${u}`, { role }),
  remove: (id: number, u: number) => api.delete(`/projects/${id}/members/${u}`),
  invites: (id: number) => api.get<Invite[]>(`/projects/${id}/invites`),
  invite: (id: number, email: string, role: Role) => api.post(`/projects/${id}/invites`, { email, role }),
  revoke: (id: number) => api.delete('/invites/' + id),
  accept: (token: string) => api.post(`/invites/${token}/accept`),
  page: (id: number) => api.get<Page>(`/projects/${id}/status-page`),
  savePage: (id: number, data: Omit<Page, 'id'>) => api.put(`/projects/${id}/status-page`, data),
  deletePage: (id: number) => api.delete(`/projects/${id}/status-page`)
}
export const monitorApi = {
  list: (p: number) => api.get<Monitor[]>(`/projects/${p}/monitors`),
  get: (id: number) => api.get<Monitor>('/monitors/' + id),
  create: (p: number, data: MonitorInput) => api.post(`/projects/${p}/monitors`, data),
  update: (id: number, data: MonitorInput) => api.put('/monitors/' + id, data),
  active: (id: number, active: boolean) => api.patch(`/monitors/${id}/status`, { active }),
  delete: (id: number) => api.delete('/monitors/' + id),
  stats: (id: number, range: string) => api.get<Stats>(`/monitors/${id}/stats`, { params: { range } }),
  checks: (id: number, page: number) => api.get<Paged<Check>>(`/monitors/${id}/checks`, { params: { page } })
}
export const incidentApi = {
  list: (p: number, status: string, page: number) => api.get<Paged<Incident>>(`/projects/${p}/incidents`, { params: { status, page } }),
  get: (id: number) => api.get<Incident>('/incidents/' + id),
  add: (id: number, message: string) => api.post(`/incidents/${id}/updates`, { message }),
  edit: (id: number, n: number, message: string) => api.put(`/incidents/${id}/updates/${n}`, { message }),
  delete: (id: number, n: number) => api.delete(`/incidents/${id}/updates/${n}`)
}
export const publicApi = { page: (slug: string) => api.get<PublicPage>('/public/status/' + slug) }
