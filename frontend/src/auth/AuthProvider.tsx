import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useState, type ReactNode } from 'react'
import toast from 'react-hot-toast'
import * as authApi from '../api/auth'
import { setUnauthorizedHandler } from '../api/client'
import type { AuthResponse, LoginRequest, RegisterRequest, User } from '../types/auth'
import { AuthContext } from './context'

const TOKEN_KEY = 'token' // also read by the axios interceptor in api/client.ts
const USER_KEY = 'user'

function loadUser(): User | null {
  const raw = localStorage.getItem(USER_KEY)
  return raw && localStorage.getItem(TOKEN_KEY) ? (JSON.parse(raw) as User) : null
}

export default function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [user, setUser] = useState<User | null>(loadUser) // stays logged in after a page refresh

  const saveSession = ({ token, user }: AuthResponse) => {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(USER_KEY, JSON.stringify(user))
    setUser(user)
  }

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    queryClient.clear() // drop cached data from the previous user
    setUser(null) // ProtectedRoute then redirects to /login
  }, [queryClient])

  // If the API rejects the token (expired after 24h, or invalid), log out.
  useEffect(() => {
    setUnauthorizedHandler(() => {
      logout()
      toast.error('Your session expired. Please log in again.', { id: 'session-expired' })
    })
    return () => setUnauthorizedHandler(null)
  }, [logout])

  const value = {
    user,
    login: async (req: LoginRequest) => saveSession(await authApi.login(req)),
    register: async (req: RegisterRequest) => saveSession(await authApi.register(req)),
    logout,
  }

  return <AuthContext value={value}>{children}</AuthContext>
}
