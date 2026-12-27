import axios from 'axios'

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
})

let accessToken = null
let refreshPromise = null

export function setAccessToken(token) {
  accessToken = token
}

export function readSessionClaims() {
  if (!accessToken) return null
  const encodedPayload = accessToken.split('.')[1]
  if (!encodedPayload) return null
  try {
    const base64Payload = encodedPayload.replace(/-/g, '+').replace(/_/g, '/')
    const normalized = base64Payload.padEnd(
      base64Payload.length + ((4 - (base64Payload.length % 4)) % 4),
      '=',
    )
    return JSON.parse(window.atob(normalized))
  } catch {
    return null
  }
}

function isPublicAuthRequest(url = '') {
  return ['/auth/login', '/auth/register', '/auth/refresh', '/auth/logout',
    '/auth/password-reset/request', '/auth/password-reset/verify', '/auth/password-reset/complete']
    .some((path) => url.endsWith(path))
}

async function refreshAccessToken() {
  if (!refreshPromise) {
    refreshPromise = apiClient.post('/auth/refresh', {})
      .then(({ data }) => {
        accessToken = data.data.accessToken
        return accessToken
      })
      .finally(() => {
        refreshPromise = null
      })
  }
  return refreshPromise
}

apiClient.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.set('Authorization', `Bearer ${accessToken}`)
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config
    if (error.response?.status !== 401
      || !originalRequest
      || originalRequest._retry
      || isPublicAuthRequest(originalRequest.url)) {
      return Promise.reject(error)
    }

    originalRequest._retry = true
    try {
      await refreshAccessToken()
      originalRequest.headers.set('Authorization', `Bearer ${accessToken}`)
      return apiClient(originalRequest)
    } catch (refreshError) {
      accessToken = null
      window.dispatchEvent(new Event('auth:expired'))
      return Promise.reject(refreshError)
    }
  },
)

export function apiErrorMessage(error) {
  const body = error.response?.data
  const details = Array.isArray(body?.errors) ? body.errors.join(' ') : ''
  return [body?.message, details].filter(Boolean).join(' — ')
    || error.message
    || 'Request failed.'
}

export async function restoreSession() {
  return refreshAccessToken()
}

export default apiClient
