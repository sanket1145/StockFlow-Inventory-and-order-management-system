import { useEffect, useMemo, useState } from 'react'
import { authService } from '../services/authService'
import { AuthContext } from './authContext'

const AUTH_KEY = 'stockflow_auth'
function decodeToken(token) {
  try {
    const payload = token.split('.')[1]
    return JSON.parse(atob(payload.replace(/-/g, '+').replace(/_/g, '/')))
  } catch {
    return null
  }
}

function readStoredAuth() {
  try {
    const stored = JSON.parse(localStorage.getItem(AUTH_KEY))
    if (!stored?.accessToken) return null
    const claims = decodeToken(stored.accessToken)
    if (claims?.exp && claims.exp * 1000 <= Date.now()) {
      localStorage.removeItem(AUTH_KEY)
      return null
    }
    return stored
  } catch {
    localStorage.removeItem(AUTH_KEY)
    return null
  }
}

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(readStoredAuth)

  useEffect(() => {
    const expired = () => setAuth(null)
    window.addEventListener('stockflow-auth-expired', expired)
    return () => window.removeEventListener('stockflow-auth-expired', expired)
  }, [])

  const login = async (credentials) => {
    const { data } = await authService.login(credentials)
    const nextAuth = {
      accessToken: data.accessToken,
      user: {
        userId: data.userId,
        username: data.username,
        email: data.email,
        roleName: data.roleName,
      },
    }
    localStorage.setItem(AUTH_KEY, JSON.stringify(nextAuth))
    setAuth(nextAuth)
    return data
  }

  const logout = () => {
    localStorage.removeItem(AUTH_KEY)
    setAuth(null)
  }

  const value = useMemo(() => {
    const role = auth?.user?.roleName?.toUpperCase()
    return {
      auth,
      user: auth?.user || null,
      isAuthenticated: Boolean(auth?.accessToken),
      isAdmin: role === 'ADMIN',
      isStaff: role === 'STAFF',
      login,
      logout,
    }
  }, [auth])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

