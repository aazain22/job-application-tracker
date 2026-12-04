import type { JobApplication, JobApplicationInput } from '../types/application'

// ---------------------------------------------------------------------------
// MOCK API: data is kept in localStorage until the Spring Boot backend exists.
// Later, swap each function body for an axios call, e.g.
//   const { data } = await api.get<JobApplication[]>('/applications')
// Pages call only these functions, so they will not need to change.
// ---------------------------------------------------------------------------

const STORAGE_KEY = 'jat-applications'

const seed: JobApplication[] = [
  { id: 1, company: 'Google', role: 'Software Engineer', status: 'APPLIED', appliedDate: '2026-11-20', location: 'Bangalore' },
  { id: 2, company: 'Microsoft', role: 'Backend Developer', status: 'INTERVIEW', appliedDate: '2026-11-15', location: 'Hyderabad' },
  { id: 3, company: 'Amazon', role: 'SDE I', status: 'REJECTED', appliedDate: '2026-11-02', location: 'Remote' },
  { id: 4, company: 'Flipkart', role: 'Java Developer', status: 'OFFER', appliedDate: '2026-10-28', location: 'Bangalore' },
]

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms))

function load(): JobApplication[] {
  const raw = localStorage.getItem(STORAGE_KEY)
  if (!raw) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(seed))
    return [...seed]
  }
  return JSON.parse(raw) as JobApplication[]
}

function save(items: JobApplication[]) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(items))
}

export async function getApplications(): Promise<JobApplication[]> {
  await delay()
  return load()
}

export async function getApplication(id: number): Promise<JobApplication> {
  await delay()
  const item = load().find((a) => a.id === id)
  if (!item) throw new Error('Application not found')
  return item
}

export async function createApplication(input: JobApplicationInput): Promise<JobApplication> {
  await delay()
  const items = load()
  const created = { ...input, id: Math.max(0, ...items.map((a) => a.id)) + 1 }
  save([...items, created])
  return created
}

export async function updateApplication(id: number, input: JobApplicationInput): Promise<JobApplication> {
  await delay()
  const updated = { ...input, id }
  save(load().map((a) => (a.id === id ? updated : a)))
  return updated
}

export async function deleteApplication(id: number): Promise<void> {
  await delay()
  save(load().filter((a) => a.id !== id))
}
