import type { AuthResponse, LoginRequest, RegisterRequest } from '../types/auth'
import { api } from './client'

// Calls the Spring Boot API: /api/auth.

// Demo account created by the backend on startup, so recruiters can try the app without signing up.
export const DEMO_USER = { email: 'demo@jobtracker.dev', password: 'demo1234' }

export async function login(req: LoginRequest): Promise<AuthResponse> {
  const { data } = await api.post<AuthResponse>('/auth/login', req)
  return data
}

export async function register(req: RegisterRequest): Promise<AuthResponse> {
  const { data } = await api.post<AuthResponse>('/auth/register', req)
  return data
}
