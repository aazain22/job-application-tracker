import { useQueryClient } from '@tanstack/react-query'
import { useState, type ReactNode } from 'react'
import * as authApi from '../api/auth'
import type { AuthResponse, User } from '../types/auth'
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

  const value = {
    user,
    login: async (req: Parameters<typeof authApi.login>[0]) => saveSession(await authApi.login(req)),
    register: async (req: Parameters<typeof authApi.register>[0]) => saveSession(await authApi.register(req)),
    logout: () => {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      queryClient.clear() // drop cached data from the previous user
      setUser(null)
    },
  }

  return <AuthContext value={value}>{children}</AuthContext>
}
