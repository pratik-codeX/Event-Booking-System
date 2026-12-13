import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { clearStoredToken, getStoredToken, setStoredToken } from '../services/apiClient'
import { getAuthUserFromToken } from '../utils/jwt'

const AuthContext = createContext(null)

function readInitialAuth() {
  const token = getStoredToken()
  if (!token) {
    return { token: null, user: null, expiredOnLoad: false }
  }
  const user = getAuthUserFromToken(token)
  if (!user) {
    clearStoredToken()
    return { token: null, user: null, expiredOnLoad: true }
  }
  return { token, user, expiredOnLoad: false }
}

export function AuthProvider({ children }) {
  const initial = useMemo(() => readInitialAuth(), [])
  const [token, setToken] = useState(initial.token)
  const [user, setUser] = useState(initial.user)
  const [authNotice, setAuthNotice] = useState(
    initial.expiredOnLoad ? 'Your session expired. Please sign in again.' : ''
  )

  const logout = useCallback((notice = '') => {
    clearStoredToken()
    setToken(null)
    setUser(null)
    setAuthNotice(notice)
  }, [])

  const loginWithToken = useCallback((jwt) => {
    const parsedUser = getAuthUserFromToken(jwt)
    if (!parsedUser) {
      clearStoredToken()
      setToken(null)
      setUser(null)
      throw new Error('Received an invalid or expired authentication token.')
    }
    setStoredToken(jwt)
    setToken(jwt)
    setUser(parsedUser)
    setAuthNotice('')
  }, [])

  const clearAuthNotice = useCallback(() => {
    setAuthNotice('')
  }, [])

  useEffect(() => {
    const handleExpired = () => {
      logout('Your session has expired or is invalid. Please sign in again.')
    }
    window.addEventListener('auth:expired', handleExpired)
    return () => window.removeEventListener('auth:expired', handleExpired)
  }, [logout])

  const value = useMemo(
    () => ({
      token,
      user,
      isAuthenticated: Boolean(token && user),
      isAdmin: user?.role === 'ADMIN',
      authNotice,
      loginWithToken,
      logout,
      clearAuthNotice,
    }),
    [token, user, authNotice, loginWithToken, logout, clearAuthNotice]
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return context
}
