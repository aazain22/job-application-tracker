import type { AuthResponse, LoginRequest, RegisterRequest, User } from '../types/auth'

// ---------------------------------------------------------------------------
// MOCK AUTH: users are kept in localStorage until the Spring Boot backend exists.
// Passwords are stored as plain text here ONLY because this is a fake, in-browser
// mock. The real backend will hash them with BCrypt and return a real JWT.
// Later, swap each function body for an axios call, e.g.
//   const { data } = await api.post<AuthResponse>('/auth/login', req)
// ---------------------------------------------------------------------------

const USERS_KEY = 'jat-users'

interface StoredUser extends User {
  password: string
}

// Demo account so recruiters can try the app without signing up.
export const DEMO_USER = { email: 'demo@jobtracker.dev', password: 'demo1234' }

const seed: StoredUser[] = [{ id: 1, name: 'Demo User', ...DEMO_USER }]

const delay = (ms = 400) => new Promise((resolve) => setTimeout(resolve, ms))

function loadUsers(): StoredUser[] {
  const raw = localStorage.getItem(USERS_KEY)
  if (!raw) {
    localStorage.setItem(USERS_KEY, JSON.stringify(seed))
    return [...seed]
  }
  return JSON.parse(raw) as StoredUser[]
}

const toResponse = ({ password: _password, ...user }: StoredUser): AuthResponse => ({
  token: `mock-token-${user.id}`,
  user,
})

export async function login(req: LoginRequest): Promise<AuthResponse> {
  await delay()
  const user = loadUsers().find(
    (u) => u.email.toLowerCase() === req.email.toLowerCase() && u.password === req.password,
  )
  if (!user) throw new Error('Invalid email or password')
  return toResponse(user)
}

export async function register(req: RegisterRequest): Promise<AuthResponse> {
  await delay()
  const users = loadUsers()
  if (users.some((u) => u.email.toLowerCase() === req.email.toLowerCase())) {
    throw new Error('An account with this email already exists')
  }
  const created: StoredUser = { ...req, id: Math.max(0, ...users.map((u) => u.id)) + 1 }
  localStorage.setItem(USERS_KEY, JSON.stringify([...users, created]))
  return toResponse(created)
}
