import axios from 'axios'

// Shared axios instance for the real backend (used once Spring Boot is ready).
// Set VITE_API_URL in .env locally and in Vercel's project settings.
export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api',
})

// Attach the JWT token to every request.
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})
