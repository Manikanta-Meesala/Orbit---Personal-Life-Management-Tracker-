import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import {
  apiRequest,
  getAccessToken,
  refreshAccessToken,
  registerSessionExpiredHandler,
  setAccessToken,
} from '@/lib/api-client'
import { useTheme } from '@/contexts/ThemeContext'
import type { AuthResponse, ThemeMode, UserProfile } from '@/types/api'

interface AuthContextValue {
  user: UserProfile | null
  isLoading: boolean
  isAuthenticated: boolean
  login: (email: string, password: string) => Promise<void>
  register: (fullName: string, email: string, password: string, timezone?: string) => Promise<void>
  logout: () => Promise<void>
  refreshProfile: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const queryClient = useQueryClient()
  const { setThemeMode } = useTheme()

  const loadProfile = useCallback(async () => {
    const profile = await apiRequest<UserProfile>('/users/profile')
    setUser(profile)
    if (profile.preferences?.themeMode) {
      setThemeMode(profile.preferences.themeMode as ThemeMode)
    }
  }, [setThemeMode])

  useEffect(() => {
    registerSessionExpiredHandler(() => {
      setAccessToken(null)
      setUser(null)
      queryClient.clear()
    })

    let cancelled = false
    ;(async () => {
      try {
        // Reuse existing in-memory token if StrictMode re-mounted after login/refresh
        if (getAccessToken()) {
          if (!cancelled) await loadProfile()
        } else {
          const refreshed = await refreshAccessToken()
          if (refreshed && !cancelled) {
            await loadProfile()
          }
        }
      } catch {
        // Transient error: don't wipe cookie/state abruptly
      } finally {
        if (!cancelled) setIsLoading(false)
      }
    })()

    return () => {
      cancelled = true
    }
  }, [loadProfile, queryClient])

  // Proactive silent token refresh every 12 minutes while signed in
  useEffect(() => {
    if (!user) return
    const timer = window.setInterval(() => {
      void refreshAccessToken().catch(() => {
        // Ignore transient network hiccups; next API call retries automatically
      })
    }, 12 * 60 * 1000)
    return () => window.clearInterval(timer)
  }, [user])

  const login = useCallback(
    async (email: string, password: string) => {
      const auth = await apiRequest<AuthResponse>('/auth/login', {
        method: 'POST',
        skipAuth: true,
        body: { email, password },
      })
      setAccessToken(auth.accessToken)
      await loadProfile()
    },
    [loadProfile],
  )

  const register = useCallback(
    async (fullName: string, email: string, password: string, timezone?: string) => {
      const auth = await apiRequest<AuthResponse>('/auth/register', {
        method: 'POST',
        skipAuth: true,
        body: { fullName, email, password, timezone },
      })
      setAccessToken(auth.accessToken)
      await loadProfile()
    },
    [loadProfile],
  )

  const logout = useCallback(async () => {
    try {
      await apiRequest<void>('/auth/logout', { method: 'POST', skipAuth: true })
    } finally {
      setAccessToken(null)
      setUser(null)
      queryClient.clear()
    }
  }, [queryClient])

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoading,
        isAuthenticated: Boolean(user),
        login,
        register,
        logout,
        refreshProfile: loadProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}
