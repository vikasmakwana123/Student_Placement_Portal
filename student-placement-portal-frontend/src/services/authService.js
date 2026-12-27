import apiClient from './apiClient'

export async function login(credentials) {
  const { data } = await apiClient.post('/auth/login', credentials)
  return data.data
}

export async function register(details) {
  const { data } = await apiClient.post('/auth/register', details)
  return data
}

export async function logout() {
  const { data } = await apiClient.post('/auth/logout', {})
  return data
}

export async function changePassword(details) {
  const { data } = await apiClient.put('/auth/change-password', details)
  return data
}

export async function requestPasswordReset(details) {
  const { data } = await apiClient.post('/auth/password-reset/request', details)
  return data.data
}

export async function verifyPasswordResetOtp(details) {
  const { data } = await apiClient.post('/auth/password-reset/verify', details)
  return data.data
}

export async function completePasswordReset(details) {
  const { data } = await apiClient.post('/auth/password-reset/complete', details)
  return data
}
