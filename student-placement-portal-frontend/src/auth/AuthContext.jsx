import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  changePassword as changePasswordRequest,
  login as loginRequest,
  logout as logoutRequest,
  register as registerRequest,
} from '../services/authService'
import { apiErrorMessage, readSessionClaims, restoreSession, setAccessToken } from '../services/apiClient'
import { AuthContext } from './AuthContext'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  const clearSession = useCallback(() => {
    setAccessToken(null)
    setUser(null)
  }, [])

  useEffect(() => {
    let active = true
    restoreSession()
      .then(() => {
        if (active) setUser(readSessionClaims())
      })
      .catch(() => {
        if (active) clearSession()
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    const handleExpired = () => clearSession()
    window.addEventListener('auth:expired', handleExpired)
    return () => {
      active = false
      window.removeEventListener('auth:expired', handleExpired)
    }
  }, [clearSession])

  const login = useCallback(async (credentials) => {
    try {
      const result = await loginRequest(credentials)
      setAccessToken(result.accessToken)
      setUser(result)
    } catch (error) {
      throw new Error(apiErrorMessage(error), { cause: error })
    }
  }, [])

  const register = useCallback(async (details) => {
    try {
      return await registerRequest(details)
    } catch (error) {
      throw new Error(apiErrorMessage(error), { cause: error })
    }
  }, [])

  const logout = useCallback(async () => {
    try {
      await logoutRequest()
    } catch (error) {
      throw new Error(apiErrorMessage(error), { cause: error })
    } finally {
      clearSession()
    }
  }, [clearSession])

  const changePassword = useCallback(async (details) => {
    try {
      const result = await changePasswordRequest(details)
      clearSession()
      return result
    } catch (error) {
      throw new Error(apiErrorMessage(error), { cause: error })
    }
  }, [clearSession])

  const value = useMemo(() => ({
    user,
    loading,
    login,
    register,
    logout,
    changePassword,
  }), [user, loading, login, register, logout, changePassword])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
