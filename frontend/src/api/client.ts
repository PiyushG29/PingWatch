import axios from 'axios'

export const api = axios.create({ baseURL: '/api', withCredentials: true })

let refreshing: Promise<unknown> | null = null

api.interceptors.response.use(response => response, async err => {
  const request = err.config as (typeof err.config & { _refreshTried?: boolean }) | undefined
  const path = String(request?.url || '')
  const skip = /\/auth\/(login|register|refresh)$/.test(path)
  if (err.response?.status !== 401 || !request || request._refreshTried || skip) return Promise.reject(err)

  request._refreshTried = true
  try {
    if (!refreshing) {
      refreshing = api.post('/auth/refresh').finally(() => { refreshing = null })
    }
    await refreshing
    return api(request)
  } catch (refreshError) {
    window.dispatchEvent(new Event('pingwatch:auth-expired'))
    return Promise.reject(refreshError)
  }
})

export function errorText(err: unknown) {
  if (axios.isAxiosError(err)) {
    const fields = err.response?.data?.fieldErrors
    if (Array.isArray(fields) && fields.length) {
      return fields.map((f: { field: string; message: string }) => f.field + ': ' + f.message).join(', ')
    }
    return err.response?.data?.message || 'Could not complete the request'
  }
  return 'Something went wrong'
}
