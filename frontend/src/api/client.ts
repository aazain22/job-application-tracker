import axios, { AxiosError } from 'axios'

// Shared axios instance for the Spring Boot API.
// Locally it calls http://localhost:8080/api. On Vercel, set VITE_API_URL in the project settings.
export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api',
})

// Attach the JWT token to every request.
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// When a logged-in request gets 401 (token expired or invalid), log the user out.
// AuthProvider registers what "log out" means.
let onUnauthorized: (() => void) | null = null
export const setUnauthorizedHandler = (handler: (() => void) | null) => {
  onUnauthorized = handler
}

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    const isAuthCall = error.config?.url?.startsWith('/auth/')
    if (error.response?.status === 401 && !isAuthCall) onUnauthorized?.()
    return Promise.reject(error)
  },
)

/** Error body sent by the backend (Spring ProblemDetail). */
interface ApiProblem {
  title?: string
  detail?: string
  errors?: Record<string, string>
}

/** Turns any error into a message that can be shown to the user. */
export function getErrorMessage(error: unknown, fallback = 'Something went wrong'): string {
  if (axios.isAxiosError<ApiProblem>(error)) {
    if (!error.response) return 'Cannot reach the server. It may be starting up, so try again in a minute.'
    const data = error.response.data
    const firstFieldError = data?.errors && Object.values(data.errors)[0]
    return firstFieldError || data?.detail || fallback
  }
  return error instanceof Error ? error.message : fallback
}

/** HTTP status of an API error, if there is one. */
export const getStatus = (error: unknown) => (axios.isAxiosError(error) ? error.response?.status : undefined)
